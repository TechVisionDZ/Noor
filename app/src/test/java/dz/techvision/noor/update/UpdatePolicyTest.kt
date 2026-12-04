package dz.techvision.noor.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Version policy: when an update exists, and when it is mandatory. */
class UpdatePolicyTest {

    private fun release(versionCode: Int, minimum: Int) = ReleaseInfo(
        versionName = "1.4.0",
        versionCode = versionCode,
        minimumSupportedVersionCode = minimum,
        releaseNotes = "- notes",
        releaseTitle = "NOOR 1.4.0",
        publishedAt = null,
        apkUrl = "https://example.test/noor.apk",
        apkAssetName = "app-release.apk",
        apkSha256 = "b".repeat(64),
        apkSizeBytes = 1024L,
        releaseUrl = "https://example.test/release",
    )

    @Test
    fun `version below the floor is mandatory`() {
        assertTrue(release(versionCode = 15, minimum = 15).isMandatoryFor(14L))
    }

    @Test
    fun `installed build equal to the floor is not mandatory`() {
        assertFalse(release(versionCode = 15, minimum = 15).isMandatoryFor(15L))
    }

    @Test
    fun `no floor means an optional update`() {
        val optional = release(versionCode = 15, minimum = 0)
        assertFalse(optional.isMandatoryFor(1L))
        assertEquals(15, optional.requiredVersionCode)
    }

    @Test
    fun `required version falls back to the published version`() {
        assertEquals(20, release(versionCode = 20, minimum = 0).requiredVersionCode)
    }

    @Test
    fun `integer version codes decide, not version names`() {
        val published = release(versionCode = 15, minimum = 0)
        val installed = AppVersion(
            versionCode = 15,
            versionName = "1.3.9",
            packageName = "dz.techvision.noor",
            signingCertificateSha256 = null,
        )
        assertFalse(published.versionCode > installed.versionCode)
    }

    @Test
    fun `mandatory gate is satisfied by the required build`() {
        val gate = MandatoryGate(
            release = release(versionCode = 15, minimum = 15),
            installed = AppVersion(15, "1.4.0", "dz.techvision.noor", null),
            fromCache = true,
        )
        assertTrue(gate.isSatisfied)
    }

    @Test
    fun `mandatory gate stays closed below the required build`() {
        val gate = MandatoryGate(
            release = release(versionCode = 16, minimum = 16),
            installed = AppVersion(15, "1.4.0", "dz.techvision.noor", null),
            fromCache = false,
        )
        assertFalse(gate.isSatisfied)
    }
}
