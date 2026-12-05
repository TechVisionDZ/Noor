package dz.techvision.noor.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The release manifest is the only source of update policy, so these tests pin
 * down exactly which documents are accepted and which are rejected.
 */
class ReleaseManifestParserTest {

    private val sha = "a".repeat(64)

    private fun manifest(
        versionCode: Int = 15,
        minimum: Int? = 15,
        sha256: String = sha,
        schemaVersion: Int = 1,
    ): String = """
        {
          "schemaVersion": $schemaVersion,
          "latestVersionName": "1.4.0",
          "latestVersionCode": $versionCode,
          ${if (minimum != null) "\"minimumSupportedVersionCode\": $minimum," else ""}
          "releaseTitle": "NOOR 1.4.0",
          "publishedAt": "2026-12-04T08:00:00Z",
          "releaseNotes": "- Fluent design\n- In-app updates",
          "apkAssetName": "app-release.apk",
          "apkSha256": "$sha256",
          "apkSizeBytes": 12345678,
          "releaseUrl": "https://github.com/TechVisionDZ/Noor/releases/tag/v1.4.0"
        }
    """.trimIndent()

    @Test
    fun `accepts a complete manifest`() {
        val result = ReleaseManifestParser.parse(manifest())
        assertTrue(result is ManifestParseResult.Valid)
        val parsed = (result as ManifestParseResult.Valid).manifest
        assertEquals(15, parsed.latestVersionCode)
        assertEquals(15, parsed.minimumSupportedVersionCode)
        assertEquals("1.4.0", parsed.latestVersionName)
        assertEquals(sha, parsed.apkSha256)
        assertEquals(12345678L, parsed.apkSizeBytes)
    }

    @Test
    fun `missing minimum supported version means optional`() {
        val result = ReleaseManifestParser.parse(manifest(minimum = null))
        assertTrue(result is ManifestParseResult.Valid)
        assertEquals(
            UpdateConfig.NO_MINIMUM_VERSION,
            (result as ManifestParseResult.Valid).manifest.minimumSupportedVersionCode,
        )
    }

    @Test
    fun `rejects missing version code`() {
        val json = """
            {
              "latestVersionName": "1.4.0",
              "apkAssetName": "app-release.apk",
              "apkSha256": "$sha"
            }
        """.trimIndent()
        assertTrue(ReleaseManifestParser.parse(json) is ManifestParseResult.Invalid)
    }

    @Test
    fun `rejects a digest that is not 64 hex characters`() {
        assertTrue(
            ReleaseManifestParser.parse(manifest(sha256 = "abc123")) is ManifestParseResult.Invalid,
        )
        assertTrue(
            ReleaseManifestParser.parse(manifest(sha256 = "z".repeat(64))) is ManifestParseResult.Invalid,
        )
    }

    @Test
    fun `rejects a minimum newer than the published version`() {
        assertTrue(
            ReleaseManifestParser.parse(manifest(versionCode = 15, minimum = 16)) is
                ManifestParseResult.Invalid,
        )
    }

    @Test
    fun `rejects an unsupported schema version`() {
        assertTrue(
            ReleaseManifestParser.parse(manifest(schemaVersion = 2)) is ManifestParseResult.Invalid,
        )
    }

    @Test
    fun `rejects malformed json`() {
        assertTrue(ReleaseManifestParser.parse("{ not json") is ManifestParseResult.Invalid)
    }

    @Test
    fun `builds release info with the manifest policy`() {
        val parsed = ReleaseManifestParser.parse(manifest()) as ManifestParseResult.Valid
        val release = ReleaseManifestParser.toReleaseInfo(
            manifest = parsed.manifest,
            apkUrl = "https://github.com/TechVisionDZ/Noor/releases/download/v1.4.0/app-release.apk",
            fallbackReleaseUrl = UpdateConfig.releasesPageUrl,
            fallbackPublishedAt = null,
            fallbackTitle = null,
            fallbackNotes = "ignored",
            fallbackSize = null,
        )
        assertEquals(15, release.versionCode)
        assertEquals(sha, release.apkSha256)
        assertTrue(release.releaseNotes.contains("Fluent"))
    }
}
