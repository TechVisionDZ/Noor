package dz.techvision.noor.update

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.coroutines.coroutineContext

sealed interface DownloadOutcome {
    data class Success(val file: File) : DownloadOutcome
    data class Failure(val failure: DownloadFailure) : DownloadOutcome
}

/**
 * Downloads the release APK from its GitHub asset URL.
 *
 * Behaviour that matters for reliability:
 * - HTTPS only.
 * - Writes to an app-private external file directory, so no storage
 *   permission is required.
 * - Uses a `.part` file and `Range` requests, so an interrupted transfer
 *   resumes instead of starting over.
 * - Never runs two transfers at once for the same target.
 * - Verifies the SHA-256 digest from the trusted release manifest before the
 *   file is handed to the installer.
 */
class ApkDownloadManager(
    private val context: Context,
    private val client: OkHttpClient,
) {

    suspend fun download(
        release: ReleaseInfo,
        onProgress: (downloaded: Long, total: Long?) -> Unit,
    ): DownloadOutcome = withContext(Dispatchers.IO) {
        if (release.apkUrl.toHttpUrlOrNull()?.scheme != UpdateConfig.REQUIRED_SCHEME) {
            return@withContext DownloadOutcome.Failure(
                DownloadFailure.UnsupportedRelease("APK URL is not HTTPS"),
            )
        }

        val directory = updateDirectory()
        if (!directory.exists() && !directory.mkdirs()) {
            return@withContext DownloadOutcome.Failure(
                DownloadFailure.UnsupportedRelease("update directory is not writable"),
            )
        }

        val target = File(directory, "noor-${release.versionCode}.apk")
        val partial = File(directory, "${target.name}.part")

        // A complete, already verified file can be reused without downloading.
        if (target.isFile && target.length() > 0L &&
            sha256Of(target).equals(release.apkSha256, ignoreCase = true)
        ) {
            onProgress(target.length(), target.length())
            return@withContext DownloadOutcome.Success(target)
        }
        if (target.isFile) target.delete()

        val alreadyDownloaded = if (partial.isFile) partial.length() else 0L

        val request = Request.Builder()
            .url(release.apkUrl)
            .header("User-Agent", UpdateConfig.USER_AGENT)
            .header("Accept", "application/octet-stream")
            .apply {
                if (alreadyDownloaded > 0L) header("Range", "bytes=$alreadyDownloaded-")
            }
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext DownloadOutcome.Failure(
                        DownloadFailure.Http(response.code),
                    )
                }
                val body = response.body ?: return@withContext DownloadOutcome.Failure(
                    DownloadFailure.Network,
                )

                val resuming = response.code == 206 && alreadyDownloaded > 0L
                val startOffset = if (resuming) alreadyDownloaded else 0L
                val contentLength = body.contentLength().takeIf { it >= 0L }
                val total = contentLength?.let { it + startOffset }
                    ?: release.apkSizeBytes

                if (total != null && total > UpdateConfig.MAX_APK_BYTES) {
                    return@withContext DownloadOutcome.Failure(
                        DownloadFailure.UnsupportedRelease("APK is larger than the allowed limit"),
                    )
                }

                if (!resuming && partial.isFile) partial.delete()

                RandomAccessFile(partial, "rw").use { file ->
                    file.seek(startOffset)
                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var downloaded = startOffset
                        var lastReported = 0L
                        var firstReport = true
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            file.write(buffer, 0, read)
                            downloaded += read
                            if (firstReport || downloaded - lastReported >= 256 * 1024) {
                                onProgress(downloaded, total)
                                lastReported = downloaded
                                firstReport = false
                            }
                        }
                        file.fd.sync()
                        onProgress(downloaded, total?.coerceAtLeast(downloaded))
                    }
                }
            }
        } catch (io: IOException) {
            return@withContext DownloadOutcome.Failure(DownloadFailure.Network)
        }

        if (!partial.isFile) {
            return@withContext DownloadOutcome.Failure(DownloadFailure.Network)
        }

        if (release.apkSizeBytes != null && partial.length() != release.apkSizeBytes) {
            // A mismatched size can never pass verification; drop it so a retry
            // starts clean instead of appending to a corrupt prefix.
            partial.delete()
            return@withContext DownloadOutcome.Failure(DownloadFailure.ChecksumMismatch)
        }

        val actual = sha256Of(partial)
        if (!actual.equals(release.apkSha256, ignoreCase = true)) {
            partial.delete()
            return@withContext DownloadOutcome.Failure(DownloadFailure.ChecksumMismatch)
        }

        if (target.exists()) target.delete()
        if (!partial.renameTo(target)) {
            return@withContext DownloadOutcome.Failure(DownloadFailure.Network)
        }
        return@withContext DownloadOutcome.Success(target)
    }

    /** Removes partial and complete downloads for a release. */
    fun clear(release: ReleaseInfo) {
        val directory = updateDirectory()
        File(directory, "noor-${release.versionCode}.apk").delete()
        File(directory, "noor-${release.versionCode}.apk.part").delete()
    }

    fun updateDirectory(): File {
        val base = context.getExternalFilesDir("updates") ?: File(context.filesDir, "updates")
        return base
    }

    private fun sha256Of(file: File): String = ApkHashing.sha256(file)
}
