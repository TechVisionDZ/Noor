package dz.techvision.noor.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PrayerTimesDao {

    @Query("SELECT * FROM prayer_times WHERE cacheKey = :cacheKey")
    suspend fun get(cacheKey: String): PrayerTimesEntity?

    /**
     * Latest cached row for a calendar date, irrespective of the location key.
     * Alarm restoration after boot has no location fix yet, but the timings
     * cached for that date are still valid for the user's registered place.
     */
    @Query("SELECT * FROM prayer_times WHERE dateIso = :dateIso ORDER BY fetchedAtEpochMillis DESC LIMIT 1")
    suspend fun getLatestForDate(dateIso: String): PrayerTimesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PrayerTimesEntity)

    /** Removes entries older than [cutoffMillis] (no naive cleanup here). */
    @Query("DELETE FROM prayer_times WHERE fetchedAtEpochMillis < :cutoffMillis")
    suspend fun pruneBefore(cutoffMillis: Long)
}
