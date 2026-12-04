package dz.techvision.noor.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Validates a downloaded APK before Android is asked to install it.
 *
 * Every failure is a hard stop. A file is accepted only when it is
 * byte-for-byte the published release (SHA-256), carries this application's
 * package name, is not a downgrade, is at least the published version, and is
 * signed by the same certificate as the installed app. That last check is what
 * makes the update installable at all: Android rejects an update signed by a
 * different key, so installing it would only fail later and more confusingly.
 */
class ApkIntegrityVerifier(private val context: Context) {

    suspend fun verify(
        apk: File,
        release: ReleaseInfo,
        installed: AppVersion,
    ): DownloadFailure? = withContext(Dispatchers.IO) {
        if (!apk.isFile || apk.length() <= 0L) return@withContext DownloadFailure.PackageMismatch
        if (apk.length() > UpdateConfig.MAX_APK_BYTES) {
            return@withContext DownloadFailure.UnsupportedRelease("APK is too large")
        }

        val digest = ApkHashing.sha256(apk)
        if (!digest.equals(release.apkSha256, ignoreCase = true)) {
            return@withContext DownloadFailure.ChecksumMismatch
        }

        val flags = PackageManager.PackageInfoFlags.of(
            PackageManager.GET_SIGNING_CERTIFICATES.toLong(),
        )
        val archive = try {
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
        } catch (t: Throwable) {
            null
        } ?: return@withContext DownloadFailure.PackageMismatch

        if (archive.packageName != context.packageName) {
            return@withContext DownloadFailure.PackageMismatch
        }

        val archiveVersionCode = archive.longVersionCode
        if (archiveVersionCode < installed.versionCode) {
            return@withContext DownloadFailure.Downgrade
        }
        if (archiveVersionCode < release.versionCode) {
            return@withContext DownloadFailure.UnsupportedRelease(
                "APK version code is older than the published release",
            )
        }

        val archiveSigner = signingCertificateSha256(archive)
        val installedSigner = installed.signingCertificateSha256
        if (archiveSigner == null || installedSigner == null || archiveSigner != installedSigner) {
            return@withContext DownloadFailure.SignatureMismatch
        }

        null
    }

    /** SHA-256 of the app's signing certificate, or null when unavailable. */
    fun signingCertificateSha256(info: PackageInfo): String? {
        val signers: Array<Signature> = info.signingInfo?.apkContentsSigners
            ?: @Suppress("DEPRECATION") (info.signatures ?: emptyArray())
        val certificate = signers.firstOrNull() ?: return null
        return ApkHashing.sha256(certificate.toByteArray())
    }
}
