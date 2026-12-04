package dz.techvision.noor.update

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Structured release metadata carried as a `noor-update.json` release asset.
 *
 * The schema is intentionally small and explicit, and the code is strict: a
 * manifest that does not carry a usable versionCode, APK asset name and a
 * SHA-256 digest is rejected rather than guessed at. The release workflow
 * generates the document (`tools/release/generate_manifest.py`) and uploads it
 * next to the APK asset it names (`app-release.apk`).
 *
 * ```json
 * {
 *   "schemaVersion": 1,
 *   "latestVersionName": "1.4.0",
 *   "latestVersionCode": 15,
 *   "minimumSupportedVersionCode": 15,
 *   "releaseTitle": "NOOR 1.4.0",
 *   "publishedAt": "2026-12-04T10:00:00Z",
 *   "releaseNotes": "- Fluent redesign\n- In-app updates",
 *   "apkAssetName": "app-release.apk",
 *   "apkSha256": "64 lowercase hex characters",
 *   "releaseUrl": "https://github.com/owner/repo/releases/tag/v1.4.0"
 * }
 * ```
 */
data class ReleaseManifest(
    val schemaVersion: Int,
    val latestVersionName: String,
    val latestVersionCode: Int,
    val minimumSupportedVersionCode: Int,
    val releaseNotes: String,
    val releaseTitle: String?,
    val publishedAt: String?,
    val apkAssetName: String,
    val apkSha256: String,
    val apkSizeBytes: Long?,
    val releaseUrl: String?,
)

sealed interface ManifestParseResult {
    data class Valid(val manifest: ReleaseManifest) : ManifestParseResult
    data class Invalid(val detail: String) : ManifestParseResult
}

object ReleaseManifestParser {
    const val SUPPORTED_SCHEMA_VERSION = 1

    fun parse(json: String): ManifestParseResult {
        val root: JsonObject = try {
            JsonParser.parseString(json).asJsonObject
        } catch (t: Throwable) {
            return ManifestParseResult.Invalid("manifest is not a JSON object")
        }

        val schemaVersion = root.optionalInt("schemaVersion") ?: SUPPORTED_SCHEMA_VERSION
        if (schemaVersion > SUPPORTED_SCHEMA_VERSION) {
            return ManifestParseResult.Invalid("unsupported schemaVersion $schemaVersion")
        }

        val versionName = root.optionalString("latestVersionName")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return ManifestParseResult.Invalid("latestVersionName is missing")

        val versionCode = root.optionalInt("latestVersionCode")
            ?: return ManifestParseResult.Invalid("latestVersionCode is missing")
        if (versionCode <= 0) {
            return ManifestParseResult.Invalid("latestVersionCode must be positive")
        }

        val minimum = root.optionalInt("minimumSupportedVersionCode") ?: UpdateConfig.NO_MINIMUM_VERSION
        if (minimum < 0 || minimum > versionCode) {
            return ManifestParseResult.Invalid("minimumSupportedVersionCode is out of range")
        }

        val apkAssetName = root.optionalString("apkAssetName")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return ManifestParseResult.Invalid("apkAssetName is missing")

        val sha = root.optionalString("apkSha256")
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.matches(Regex("[0-9a-f]{64}")) }
            ?: return ManifestParseResult.Invalid("apkSha256 must be 64 hex characters")

        val size = root.optionalLong("apkSizeBytes")?.takeIf { it in 1..UpdateConfig.MAX_APK_BYTES }

        val notes = root.optionalString("releaseNotes").orEmpty()

        return ManifestParseResult.Valid(
            ReleaseManifest(
                schemaVersion = schemaVersion,
                latestVersionName = versionName,
                latestVersionCode = versionCode,
                minimumSupportedVersionCode = minimum,
                releaseNotes = notes,
                releaseTitle = root.optionalString("releaseTitle")?.takeIf { it.isNotBlank() },
                publishedAt = root.optionalString("publishedAt")?.takeIf { it.isNotBlank() },
                apkAssetName = apkAssetName,
                apkSha256 = sha,
                apkSizeBytes = size,
                releaseUrl = root.optionalString("releaseUrl")?.takeIf { it.isNotBlank() },
            ),
        )
    }

    /** Builds a release from a validated manifest plus the resolved APK asset. */
    fun toReleaseInfo(
        manifest: ReleaseManifest,
        apkUrl: String,
        fallbackReleaseUrl: String,
        fallbackPublishedAt: String?,
        fallbackTitle: String?,
        fallbackNotes: String,
        fallbackSize: Long?,
    ): ReleaseInfo = ReleaseInfo(
        versionName = manifest.latestVersionName,
        versionCode = manifest.latestVersionCode,
        minimumSupportedVersionCode = manifest.minimumSupportedVersionCode,
        releaseNotes = manifest.releaseNotes.ifBlank { fallbackNotes },
        releaseTitle = manifest.releaseTitle ?: fallbackTitle,
        publishedAt = manifest.publishedAt ?: fallbackPublishedAt,
        apkUrl = apkUrl,
        apkAssetName = manifest.apkAssetName,
        apkSha256 = manifest.apkSha256,
        apkSizeBytes = manifest.apkSizeBytes ?: fallbackSize,
        releaseUrl = manifest.releaseUrl ?: fallbackReleaseUrl,
    )

    private fun JsonObject.optionalString(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString

    private fun JsonObject.optionalInt(name: String): Int? =
        get(name)?.takeIf { it.isJsonPrimitive }?.let {
            runCatching { it.asInt }.getOrNull()
        }

    private fun JsonObject.optionalLong(name: String): Long? =
        get(name)?.takeIf { it.isJsonPrimitive }?.let {
            runCatching { it.asLong }.getOrNull()
        }
}
