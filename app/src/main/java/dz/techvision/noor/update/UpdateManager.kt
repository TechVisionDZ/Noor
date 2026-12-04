package dz.techvision.noor.update

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Orchestrates the update flow: check, policy, download, verify, install and
 * post-install verification. UI never talks to the network or the package
 * manager directly.
 *
 * Reliability rules implemented here:
 * - A network or API failure never creates a mandatory update by itself.
 * - A previously confirmed mandatory policy is honoured offline (the cache
 *   stores the minimum supported versionCode), and only while the installed
 *   build is still below it.
 * - Success is only reported after the installed versionCode is re-read.
 */
class UpdateManager(
    private val context: Context,
    private val repository: GitHubReleaseRepository,
    private val downloadManager: ApkDownloadManager,
    private val verifier: ApkIntegrityVerifier,
    private val installer: ApkInstallationManager,
    private val preferences: UpdatePreferences,
    private val clock: () -> Long = System::currentTimeMillis,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {

    private val _state = MutableStateFlow(
        UpdateUiState(
            installed = readInstalled(),
            lastCheckedAt = preferences.lastCheckAt(),
            lastSuccessfulCheckAt = preferences.lastSuccessfulCheckAt(),
        ),
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _gate = MutableStateFlow<MandatoryGate?>(null)
    val gate: StateFlow<MandatoryGate?> = _gate.asStateFlow()

    private val checkMutex = Mutex()
    private var downloadJob: Job? = null

    private val installListener: (String?) -> Unit = { message -> onInstallResult(message) }

    init {
        val installed = _state.value.installed
        _gate.value = preferences.cachedMandatoryRelease(installed.versionCode)
            ?.let { MandatoryGate(it, installed, fromCache = true) }
        UpdateInstallBus.subscribe(installListener)
    }

    /** Re-reads the installed package; used on resume and after an install. */
    fun refreshInstalled() {
        val previous = _state.value.installed
        val installed = readInstalled()
        val now = clock()
        _state.update { current ->
            val status = current.status
            val updatedStatus = when {
                status is UpdateStatus.Available &&
                    installed.versionCode >= status.release.versionCode -> UpdateStatus.UpToDate(
                    current = installed,
                    latestVersionName = status.release.versionName,
                    latestVersionCode = status.release.versionCode,
                )
                status is UpdateStatus.Available -> status.copy(current = installed)
                status is UpdateStatus.UpToDate -> status.copy(current = installed)
                else -> status
            }
            current.copy(
                installed = installed,
                status = updatedStatus,
                installation = current.installation.copy(
                    verifiedInstalledVersionCode = if (installed.versionCode != previous.versionCode) {
                        installed.versionCode
                    } else {
                        current.installation.verifiedInstalledVersionCode
                    },
                    awaitingUserConfirmation = if (installed.versionCode != previous.versionCode) {
                        false
                    } else {
                        current.installation.awaitingUserConfirmation
                    },
                ),
            )
        }
        refreshGate(installed, usedCache = false, atMillis = now)
    }

    /**
     * Checks GitHub. Automatic checks are throttled; manual checks always hit
     * the network (with a conditional request when a validator exists).
     */
    suspend fun checkForUpdates(manual: Boolean) {
        val installed = readInstalled()
        _state.update { it.copy(installed = installed) }
        val now = clock()

        if (!manual) {
            val last = preferences.lastCheckAt()
            if (last != null && now - last in 0 until UpdateConfig.AUTOMATIC_CHECK_INTERVAL_MS) {
                // Throttled: reuse the last confirmed answer instead of leaving
                // the UI blank, and never turn a throttle into a failure.
                if (_state.value.status is UpdateStatus.Idle) {
                    preferences.cachedRelease()?.let { applyCachedRelease(it, installed) }
                } else {
                    refreshGate(installed, usedCache = true, atMillis = now)
                }
                return
            }
        }

        checkMutex.withLock {
            _state.update { it.copy(status = UpdateStatus.Checking, installed = installed) }
            preferences.recordCheckAttempt(now)

            if (!hasInternet()) {
                applyFailure(UpdateFailure.Network, installed, now)
                return@withLock
            }

            when (val result = repository.fetchLatestRelease(preferences.etag())) {
                is ReleaseFetchResult.Success -> applyRelease(result.release, installed, result.etag, now)
                ReleaseFetchResult.NotModified -> {
                    val cached = preferences.cachedRelease()
                    if (cached != null) {
                        applyRelease(cached, installed, preferences.etag(), now, fromCache = true)
                    } else {
                        applyFailure(
                            UpdateFailure.InvalidMetadata("cached release is unavailable"),
                            installed,
                            now,
                        )
                    }
                }
                is ReleaseFetchResult.Failure -> applyFailure(result.failure, installed, now)
            }
        }
    }

    /** Downloads, verifies and starts installation of the offered release. */
    fun startUpdate() {
        // Falls back to the mandatory gate's release so an offline cached
        // requirement is still actionable.
        val release = (_state.value.status as? UpdateStatus.Available)?.release
            ?: _gate.value?.release
            ?: return
        if (_state.value.download.running) return

        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.update {
                it.copy(
                    download = DownloadUiState(running = true),
                    installation = InstallationUiState(
                        verifiedInstalledVersionCode = it.installation.verifiedInstalledVersionCode,
                    ),
                )
            }

            val outcome = downloadManager.download(release) { downloaded, total ->
                _state.update { current ->
                    current.copy(
                        download = current.download.copy(
                            downloadedBytes = downloaded,
                            totalBytes = total ?: current.download.totalBytes,
                        ),
                    )
                }
            }

            when (outcome) {
                is DownloadOutcome.Failure -> _state.update {
                    it.copy(download = it.download.copy(running = false, failure = outcome.failure))
                }

                is DownloadOutcome.Success -> {
                    _state.update {
                        it.copy(
                            download = it.download.copy(
                                running = false,
                                downloadedBytes = outcome.file.length(),
                                totalBytes = it.download.totalBytes ?: outcome.file.length(),
                            ),
                        )
                    }

                    val installed = readInstalled()
                    val verification = verifier.verify(outcome.file, release, installed)
                    if (verification != null) {
                        if (verification == DownloadFailure.ChecksumMismatch ||
                            verification == DownloadFailure.SignatureMismatch
                        ) {
                            downloadManager.clear(release)
                        }
                        _state.update {
                            it.copy(download = it.download.copy(failure = verification))
                        }
                        return@launch
                    }

                    if (!installer.canRequestPackageInstalls()) {
                        _state.update {
                            it.copy(
                                installation = it.installation.copy(needsInstallPermission = true),
                            )
                        }
                        return@launch
                    }

                    when (val failure = installer.install(outcome.file)) {
                        null -> _state.update {
                            it.copy(
                                installation = it.installation.copy(
                                    awaitingUserConfirmation = true,
                                    needsInstallPermission = false,
                                ),
                            )
                        }
                        InstallationFailure.PermissionDenied -> _state.update {
                            it.copy(
                                installation = it.installation.copy(needsInstallPermission = true),
                            )
                        }
                        else -> _state.update {
                            it.copy(installation = it.installation.copy(failure = failure))
                        }
                    }
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update {
            it.copy(download = it.download.copy(running = false, failure = DownloadFailure.Cancelled))
        }
    }

    /** Clears transient download/installation errors without touching status. */
    fun clearTransientError() {
        _state.update {
            it.copy(
                download = it.download.copy(failure = null),
                installation = it.installation.copy(
                    failure = null,
                    needsInstallPermission = false,
                ),
            )
        }
    }

    fun installPermissionIntent() = installer.unknownSourcesSettingsIntent()

    fun canRequestPackageInstalls(): Boolean = installer.canRequestPackageInstalls()

    private fun onInstallResult(message: String?) {
        scope.launch {
            _state.update {
                it.copy(
                    installation = it.installation.copy(
                        awaitingUserConfirmation = false,
                        failure = message?.let(InstallationFailure::Rejected),
                    ),
                )
            }
            // The system installer writes asynchronously; re-read shortly after
            // the broadcast so the version check sees the new package.
            delay(400)
            refreshInstalled()
        }
    }

    private fun applyRelease(
        release: ReleaseInfo,
        installed: AppVersion,
        etag: String?,
        now: Long,
        fromCache: Boolean = false,
    ) {
        preferences.recordSuccessfulCheck(now, release, etag)
        val mandatory = release.isMandatoryFor(installed.versionCode)
        val status: UpdateStatus = if (release.versionCode > installed.versionCode) {
            UpdateStatus.Available(release = release, current = installed, mandatory = mandatory)
        } else {
            UpdateStatus.UpToDate(
                current = installed,
                latestVersionName = release.versionName,
                latestVersionCode = release.versionCode,
            )
        }
        _state.update {
            it.copy(
                installed = installed,
                status = status,
                lastCheckedAt = now,
                lastSuccessfulCheckAt = now,
            )
        }
        _gate.value = if (mandatory) {
            MandatoryGate(release, installed, fromCache = fromCache)
        } else {
            null
        }
    }

    /**
     * Publishes an already-confirmed release without recording a new check, so
     * result of a previously successful check can be reused while throttled.
     */
    private fun applyCachedRelease(release: ReleaseInfo, installed: AppVersion) {
        val mandatory = release.isMandatoryFor(installed.versionCode)
        val status: UpdateStatus = if (release.versionCode > installed.versionCode) {
            UpdateStatus.Available(release = release, current = installed, mandatory = mandatory)
        } else {
            UpdateStatus.UpToDate(
                current = installed,
                latestVersionName = release.versionName,
                latestVersionCode = release.versionCode,
            )
        }
        _state.update { it.copy(installed = installed, status = status) }
        _gate.value = if (mandatory) {
            MandatoryGate(release, installed, fromCache = true)
        } else {
            null
        }
    }

    private fun applyFailure(failure: UpdateFailure, installed: AppVersion, now: Long) {
        val cachedMandatory = preferences.cachedMandatoryRelease(installed.versionCode)
        val cached = cachedMandatory ?: preferences.cachedRelease()
        _state.update {
            it.copy(
                installed = installed,
                status = UpdateStatus.Unavailable(
                    failure = failure,
                    cachedRelease = cached,
                    cachedMandatory = cachedMandatory != null,
                ),
                lastCheckedAt = now,
            )
        }
        _gate.value = cachedMandatory?.let {
            MandatoryGate(it, installed, fromCache = true)
        }
    }

    /**
     * Re-evaluates the mandatory gate without a network call, so returning from
     * the installer can immediately unlock the app.
     */
    private fun refreshGate(installed: AppVersion, usedCache: Boolean, atMillis: Long) {
        val status = _state.value.status
        val release = when (status) {
            is UpdateStatus.Available -> status.release
            else -> preferences.cachedRelease()
        }
        val mandatory = release != null && release.isMandatoryFor(installed.versionCode)
        _gate.value = if (release != null && mandatory) {
            MandatoryGate(release, installed, fromCache = usedCache)
        } else {
            null
        }
    }

    private fun readInstalled(): AppVersion {
        val packageManager = context.packageManager
        val info = try {
            packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(
                    PackageManager.GET_SIGNING_CERTIFICATES.toLong(),
                ),
            )
        } catch (t: Throwable) {
            null
        } ?: return AppVersion(0L, "", context.packageName, null)

        return AppVersion(
            versionCode = info.longVersionCode,
            versionName = info.versionName.orEmpty(),
            packageName = context.packageName,
            signingCertificateSha256 = verifier.signingCertificateSha256(info),
        )
    }

    private fun hasInternet(): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
