package dz.techvision.noor.update

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson

/**
 * Persisted update state.
 *
 * Separate from the user's settings store on purpose: this is operational
 * data (validators, cached release, confirmed policy) and it must never touch,
 * migrate or reset the user's preferences, bookmarks or prayer cache.
 */
class UpdatePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val gson = Gson()

    fun lastCheckAt(): Long? = prefs.getLong(KEY_LAST_CHECK, 0L).takeIf { it > 0L }

    fun lastSuccessfulCheckAt(): Long? = prefs.getLong(KEY_LAST_SUCCESS, 0L).takeIf { it > 0L }

    fun etag(): String? = prefs.getString(KEY_ETAG, null)

    fun cachedRelease(): ReleaseInfo? {
        val json = prefs.getString(KEY_CACHED_RELEASE, null) ?: return null
        return runCatching { gson.fromJson(json, ReleaseInfo::class.java) }.getOrNull()
    }

    /**
     * The minimum supported versionCode confirmed by the last successful check.
     * Zero means no confirmed floor.
     */
    fun confirmedMinimumSupportedVersionCode(): Int =
        prefs.getInt(KEY_CONFIRMED_MINIMUM, UpdateConfig.NO_MINIMUM_VERSION)

    fun recordCheckAttempt(atMillis: Long) {
        prefs.edit().putLong(KEY_LAST_CHECK, atMillis).apply()
    }

    fun recordSuccessfulCheck(
        atMillis: Long,
        release: ReleaseInfo,
        etag: String?,
    ) {
        val json = runCatching { gson.toJson(release) }.getOrNull()
        prefs.edit()
            .putLong(KEY_LAST_CHECK, atMillis)
            .putLong(KEY_LAST_SUCCESS, atMillis)
            .putInt(KEY_CONFIRMED_MINIMUM, release.minimumSupportedVersionCode)
            .apply {
                if (json != null) putString(KEY_CACHED_RELEASE, json)
                if (etag != null) putString(KEY_ETAG, etag) else remove(KEY_ETAG)
            }
            .apply()
    }

    fun clearConfirmedPolicy() {
        prefs.edit().remove(KEY_CONFIRMED_MINIMUM).apply()
    }

    /**
     * A previously confirmed policy, used to keep a mandatory requirement even
     * when the network is down. It is honoured only while the installed build
     * is still below the confirmed floor, which is what stops it from ever
     * locking a user who has already updated.
     */
    fun cachedMandatoryRelease(installedVersionCode: Long): ReleaseInfo? {
        val floor = confirmedMinimumSupportedVersionCode()
        if (floor <= 0 || installedVersionCode >= floor) return null
        val cached = cachedRelease() ?: return null
        if (cached.minimumSupportedVersionCode <= 0) return null
        if (installedVersionCode >= cached.minimumSupportedVersionCode) return null
        return cached
    }

    companion object {
        private const val FILE_NAME = "noor_update_state"
        private const val KEY_LAST_CHECK = "last_check_at"
        private const val KEY_LAST_SUCCESS = "last_success_at"
        private const val KEY_ETAG = "release_etag"
        private const val KEY_CACHED_RELEASE = "cached_release"
        private const val KEY_CONFIRMED_MINIMUM = "confirmed_minimum_supported_version_code"
    }
}
