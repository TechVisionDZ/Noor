package dz.techvision.noor.update

/**
 * Domain model for the update system. Kept free of Android types so the policy
 * and comparison logic can be unit tested on the JVM.
 */

/** The installed application's identity, as reported by the package manager. */
data class AppVersion(
    val versionCode: Long,
    val versionName: String,
    val packageName: String,
    val signingCertificateSha256: String?,
)

/**
 * A published release, resolved from the GitHub release plus its structured
 * metadata manifest.
 */
data class ReleaseInfo(
    val versionName: String,
    val versionCode: Int,
    /** Installed builds below this are no longer supported. 0 = no floor. */
    val minimumSupportedVersionCode: Int,
    val releaseNotes: String,
    val releaseTitle: String?,
    val publishedAt: String?,
    val apkUrl: String,
    val apkAssetName: String,
    val apkSha256: String,
    val apkSizeBytes: Long?,
    val releaseUrl: String,
) {
    /** True when this build is below the published support floor. */
    fun isMandatoryFor(installedVersionCode: Long): Boolean =
        minimumSupportedVersionCode > 0 && installedVersionCode < minimumSupportedVersionCode

    val requiredVersionCode: Int
        get() = if (minimumSupportedVersionCode > 0) minimumSupportedVersionCode else versionCode
}

/** Why an update check could not produce a trustworthy answer. */
sealed interface UpdateFailure {
    /** No usable network connection. */
    data object Network : UpdateFailure

    /** The server answered with an unexpected status. */
    data class Http(val code: Int) : UpdateFailure

    /** GitHub's unauthenticated rate limit was hit. */
    data object RateLimited : UpdateFailure

    /** No published release exists (or the repository is not publicly readable). */
    data object NoRelease : UpdateFailure

    /** The release exists but its metadata is missing or malformed. */
    data class InvalidMetadata(val detail: String) : UpdateFailure

    /** The response could not be parsed at all. */
    data object MalformedResponse : UpdateFailure
}

/** Outcome of talking to GitHub. */
sealed interface ReleaseFetchResult {
    data class Success(
        val release: ReleaseInfo,
        /** Validator for a conditional re-request, when GitHub supplied one. */
        val etag: String?,
    ) : ReleaseFetchResult

    /** The cached copy is still current. */
    data object NotModified : ReleaseFetchResult

    data class Failure(val failure: UpdateFailure) : ReleaseFetchResult
}

/** What the UI should say about update availability. */
sealed interface UpdateStatus {
    /** No check has completed yet in this process. */
    data object Idle : UpdateStatus

    data object Checking : UpdateStatus

    data class UpToDate(
        val current: AppVersion,
        val latestVersionName: String?,
        val latestVersionCode: Int?,
    ) : UpdateStatus

    data class Available(
        val release: ReleaseInfo,
        val current: AppVersion,
        val mandatory: Boolean,
    ) : UpdateStatus

    /**
     * The check could not complete. A previously confirmed policy is reported
     * alongside it so the UI can explain an offline mandatory state, but a
     * failure alone never creates one.
     */
    data class Unavailable(
        val failure: UpdateFailure,
        val cachedRelease: ReleaseInfo?,
        val cachedMandatory: Boolean,
    ) : UpdateStatus
}

/** Progress of the APK download. */
data class DownloadUiState(
    val running: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val failure: DownloadFailure? = null,
) {
    val fraction: Float?
        get() = totalBytes?.takeIf { it > 0L }?.let { (downloadedBytes.toFloat() / it).coerceIn(0f, 1f) }
}

/** Installation lifecycle, tracked separately from the download. */
data class InstallationUiState(
    val awaitingUserConfirmation: Boolean = false,
    val needsInstallPermission: Boolean = false,
    val failure: InstallationFailure? = null,
    val verifiedInstalledVersionCode: Long? = null,
)

sealed interface DownloadFailure {
    data object Network : DownloadFailure
    data class Http(val code: Int) : DownloadFailure
    data object ChecksumMismatch : DownloadFailure
    data object PackageMismatch : DownloadFailure
    data object Downgrade : DownloadFailure
    data object SignatureMismatch : DownloadFailure
    data class UnsupportedRelease(val detail: String) : DownloadFailure
    data object Cancelled : DownloadFailure
}

sealed interface InstallationFailure {
    data object PermissionDenied : InstallationFailure
    data object SessionFailed : InstallationFailure
    data class Rejected(val detail: String) : InstallationFailure
}

/** Full UI state for the update surface and the mandatory gate. */
data class UpdateUiState(
    val installed: AppVersion = AppVersion(0L, "", "", null),
    val status: UpdateStatus = UpdateStatus.Idle,
    val lastCheckedAt: Long? = null,
    val lastSuccessfulCheckAt: Long? = null,
    val download: DownloadUiState = DownloadUiState(),
    val installation: InstallationUiState = InstallationUiState(),
) {
    /** The release that must be installed before the app can be used, if any. */
    val mandatoryRelease: ReleaseInfo?
        get() {
            val available = status as? UpdateStatus.Available ?: return null
            return available.release.takeIf { available.mandatory && installed.versionCode > 0L }
        }

    val isBusy: Boolean
        get() = status is UpdateStatus.Checking || download.running
}

/** A confirmed, non-bypassable update requirement. */
data class MandatoryGate(
    val release: ReleaseInfo,
    val installed: AppVersion,
    /** True when the requirement comes from a cached check (offline). */
    val fromCache: Boolean,
) {
    val isSatisfied: Boolean
        get() = installed.versionCode >= release.requiredVersionCode
}
