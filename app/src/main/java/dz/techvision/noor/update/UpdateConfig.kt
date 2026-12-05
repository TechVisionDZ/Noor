package dz.techvision.noor.update

/**
 * Distribution configuration for the in-app GitHub update system.
 *
 * The repository is the one documented in this project's README. It is not a
 * secret: only the public GitHub Releases API is used, and no credential is
 * ever embedded in the APK. A private repository cannot be read by a shipped
 * app without leaking a token, so private distribution requires a different,
 * authenticated channel (see RELEASE.md).
 */
object UpdateConfig {
    const val GITHUB_OWNER = "TechVisionDZ"
    const val GITHUB_REPO = "Noor"

    /** Published manifest asset that carries the release policy. */
    const val MANIFEST_ASSET_NAME = "noor-update.json"

    /** Human-facing releases page. */
    val releasesPageUrl: String = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    /** Public GitHub REST endpoint for the latest full release. */
    val latestReleaseApiUrl: String =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    const val USER_AGENT = "Noor-Android-Updater"

    /** An automatic check is attempted at most this often. */
    const val AUTOMATIC_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

    /** A successful in-memory response is reused for this long. */
    const val RESPONSE_CACHE_TTL_MS = 5 * 60 * 1000L

    /** Manifest and APK are only downloaded over HTTPS. */
    const val REQUIRED_SCHEME = "https"

    const val MAX_MANIFEST_BYTES = 128L * 1024L

    /** Sanity ceiling for the APK asset, so a bad manifest cannot fill storage. */
    const val MAX_APK_BYTES = 300L * 1024L * 1024L

    /** Network timeouts. */
    const val CONNECT_TIMEOUT_SECONDS = 20L
    const val READ_TIMEOUT_SECONDS = 30L
    const val DOWNLOAD_READ_TIMEOUT_SECONDS = 90L

    /**
     * Fallback minimum supported version when a manifest omits it. Zero means
     * "no mandatory floor": the update is optional.
     */
    const val NO_MINIMUM_VERSION = 0

    val shareMessageTemplate: String
        get() = "Discover NOOR!\n\nDownload the application:\n%s"
}
