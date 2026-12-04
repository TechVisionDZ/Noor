package dz.techvision.noor.update

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream

/**
 * Reads the latest NOOR release from the public GitHub Releases API.
 *
 * The release body is not trusted as policy: the version code, minimum
 * supported version and APK digest live in the structured `noor-update.json`
 * asset. A release without that asset is reported as invalid metadata instead
 * of being treated as an update.
 *
 * No credential is used. If the repository is private, GitHub answers 404 for
 * an unauthenticated client and the app reports "no release" — see
 * RELEASE.md for the supported distribution options.
 */
class GitHubReleaseRepository(
    private val client: OkHttpClient,
    private val releaseEndpoint: String = UpdateConfig.latestReleaseApiUrl,
) {

    suspend fun fetchLatestRelease(etag: String?): ReleaseFetchResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(releaseEndpoint)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", UpdateConfig.USER_AGENT)
            .apply { if (etag != null) header("If-None-Match", etag) }
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 304 -> ReleaseFetchResult.NotModified
                    response.code == 200 -> {
                        val body = response.body?.string()
                            ?: return@use ReleaseFetchResult.Failure(UpdateFailure.MalformedResponse)
                        val newEtag = response.header("ETag")
                        parseRelease(body, newEtag)
                    }
                    response.code == 403 || response.code == 429 ->
                        ReleaseFetchResult.Failure(UpdateFailure.RateLimited)
                    response.code == 404 -> ReleaseFetchResult.Failure(UpdateFailure.NoRelease)
                    else -> ReleaseFetchResult.Failure(UpdateFailure.Http(response.code))
                }
            }
        } catch (io: IOException) {
            ReleaseFetchResult.Failure(UpdateFailure.Network)
        } catch (t: Throwable) {
            ReleaseFetchResult.Failure(UpdateFailure.MalformedResponse)
        }
    }

    private fun parseRelease(json: String, etag: String?): ReleaseFetchResult {
        val root: JsonObject = try {
            JsonParser.parseString(json).asJsonObject
        } catch (t: Throwable) {
            return ReleaseFetchResult.Failure(UpdateFailure.MalformedResponse)
        }

        if (root.get("draft")?.asBoolean == true) {
            return ReleaseFetchResult.Failure(UpdateFailure.NoRelease)
        }

        val assets = root.getAsJsonArray("assets") ?: return ReleaseFetchResult.Failure(
            UpdateFailure.InvalidMetadata("release has no assets"),
        )

        var manifestUrl: String? = null
        val apkAssets = mutableMapOf<String, Asset>()

        for (element in assets) {
            val asset = element.asJsonObject
            val name = asset.stringOrNull("name") ?: continue
            val url = asset.stringOrNull("browser_download_url") ?: continue
            if (url.toHttpUrlOrNull()?.scheme != UpdateConfig.REQUIRED_SCHEME) continue
            if (name == UpdateConfig.MANIFEST_ASSET_NAME) {
                manifestUrl = url
            } else {
                apkAssets[name] = Asset(
                    name = name,
                    url = url,
                    digest = asset.stringOrNull("digest"),
                    sizeBytes = asset.get("size")?.takeIf { it.isJsonPrimitive }?.asLong,
                )
            }
        }

        val resolvedManifestUrl = manifestUrl ?: return ReleaseFetchResult.Failure(
            UpdateFailure.InvalidMetadata("${UpdateConfig.MANIFEST_ASSET_NAME} asset is missing"),
        )

        val manifestJson = try {
            fetchText(resolvedManifestUrl, UpdateConfig.MAX_MANIFEST_BYTES)
        } catch (io: IOException) {
            return ReleaseFetchResult.Failure(UpdateFailure.Network)
        } ?: return ReleaseFetchResult.Failure(
            UpdateFailure.InvalidMetadata("release manifest could not be downloaded"),
        )

        val manifest = when (val parsed = ReleaseManifestParser.parse(manifestJson)) {
            is ManifestParseResult.Invalid -> return ReleaseFetchResult.Failure(
                UpdateFailure.InvalidMetadata(parsed.detail),
            )
            is ManifestParseResult.Valid -> parsed.manifest
        }

        val apkAsset = apkAssets[manifest.apkAssetName]
            ?: return ReleaseFetchResult.Failure(
                UpdateFailure.InvalidMetadata("APK asset '${manifest.apkAssetName}' is missing"),
            )

        // If GitHub also published a digest, it must agree with the manifest.
        val publishedDigest = apkAsset.digest?.removePrefix("sha256:")?.lowercase()
        if (publishedDigest != null && publishedDigest.matches(Regex("[0-9a-f]{64}")) &&
            publishedDigest != manifest.apkSha256
        ) {
            return ReleaseFetchResult.Failure(
                UpdateFailure.InvalidMetadata("APK digest does not match the manifest"),
            )
        }

        val release = ReleaseManifestParser.toReleaseInfo(
            manifest = manifest,
            apkUrl = apkAsset.url,
            fallbackReleaseUrl = root.stringOrNull("html_url") ?: UpdateConfig.releasesPageUrl,
            fallbackPublishedAt = root.stringOrNull("published_at"),
            fallbackTitle = root.stringOrNull("name") ?: root.stringOrNull("tag_name"),
            fallbackNotes = root.stringOrNull("body").orEmpty(),
            fallbackSize = apkAsset.sizeBytes,
        )

        return ReleaseFetchResult.Success(release = release, etag = etag)
    }

    /** Downloads a small text asset (the manifest) with a hard size ceiling. */
    private fun fetchText(url: String, maxBytes: Long): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", UpdateConfig.USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: return null
            if (body.contentLength() > maxBytes) return null
            val stream = body.byteStream()
            return stream.readAtMost(maxBytes)?.toString(Charsets.UTF_8)
        }
    }

    private fun InputStream.readAtMost(maxBytes: Long): ByteArray? {
        val buffer = ByteArray(8 * 1024)
        val out = java.io.ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun JsonObject.stringOrNull(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString

    private data class Asset(
        val name: String,
        val url: String,
        val digest: String?,
        val sizeBytes: Long?,
    )
}
