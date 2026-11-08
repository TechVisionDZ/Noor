package dz.techvision.noor.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import dz.techvision.noor.domain.model.DailyPrayerSchedule
import dz.techvision.noor.domain.model.GeographicPoint
import dz.techvision.noor.domain.model.LocationMode
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

object PrayerAlarmScheduler {
    private const val TAG = "PrayerAlarmScheduler"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    private const val ACTION_PRAYER_ALARM = "dz.techvision.noor.ACTION_PRAYER_ALARM"

    fun scheduleAlarms(
        context: Context,
        schedule: DailyPrayerSchedule,
        notificationsEnabled: Boolean,
        prayerRemindersEnabled: Boolean,
    ) {
        scheduleAlarms(context, listOf(schedule), notificationsEnabled, prayerRemindersEnabled)
    }

    fun scheduleAlarms(
        context: Context,
        schedules: List<DailyPrayerSchedule>,
        notificationsEnabled: Boolean,
        prayerRemindersEnabled: Boolean,
    ) {
        scheduleAlarms(
            context = context,
            schedules = schedules,
            notificationsEnabled = notificationsEnabled,
            prayerRemindersEnabled = prayerRemindersEnabled,
            adhanEnabled = readAdhanFlags(),
        )
    }

    /**
     * Scheduling core with the per-prayer flags and clock supplied by the
     * caller. Kept internal so tests can exercise every branch without owning
     * the persistent DataStore.
     */
    internal fun scheduleAlarms(
        context: Context,
        schedules: List<DailyPrayerSchedule>,
        notificationsEnabled: Boolean,
        prayerRemindersEnabled: Boolean,
        adhanEnabled: Map<PrayerName, Boolean>,
        nowProvider: (ZoneId) -> ZonedDateTime = { zone -> ZonedDateTime.now(zone) },
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Replace whatever was previously scheduled for these dates. This is
        // also what makes disabling a single prayer remove its pending alarm.
        for (schedule in schedules) {
            cancelAlarms(context, schedule)
        }

        if (!notificationsEnabled || !prayerRemindersEnabled) return

        val exactAlarmsAllowed = canScheduleExactAlarms(context)

        for (schedule in schedules) {
            val zoneId = runCatching { ZoneId.of(schedule.timezone) }
                .getOrDefault(ZoneId.systemDefault())
            val now = nowProvider(zoneId)

            for (prayerTime in schedule.prayers) {
                if (!prayerTime.prayer.isObligatoryPrayer) continue
                if (adhanEnabled[prayerTime.prayer] == false) continue

                val prayerDateTime = ZonedDateTime.of(schedule.date, prayerTime.time, zoneId)
                if (!prayerDateTime.isAfter(now)) continue

                val triggerAtMillis = prayerDateTime.toInstant().toEpochMilli()
                val requestCode = generateRequestCode(schedule.date, prayerTime.prayer.ordinal)
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = ACTION_PRAYER_ALARM
                    putExtra(EXTRA_PRAYER_NAME, prayerTime.prayer.name)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                scheduleAlarm(
                    alarmManager = alarmManager,
                    triggerAtMillis = triggerAtMillis,
                    pendingIntent = pendingIntent,
                    prayerName = prayerTime.prayer.name,
                    exactAlarmsAllowed = exactAlarmsAllowed,
                )
            }
        }
    }

    /**
     * Exact alarms are required for a prayer time that must not drift into the
     * next hour. When the user has not granted "Alarms & reminders" on
     * Android 12+, [AlarmManager.setAlarmClock] is *not* a fallback: it needs
     * the same permission and throws. The only safe degradation is an inexact
     * alarm, which still fires (possibly slightly late) instead of silently
     * dropping the prayer.
     */
    private fun scheduleAlarm(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        prayerName: String,
        exactAlarmsAllowed: Boolean,
    ) {
        if (exactAlarmsAllowed) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                Log.d(TAG, "Scheduled exact alarm for $prayerName at $triggerAtMillis")
                return
            } catch (e: SecurityException) {
                Log.w(TAG, "Exact alarm rejected for $prayerName, falling back to inexact", e)
            } catch (e: Exception) {
                Log.e(TAG, "Unable to schedule exact alarm for $prayerName, falling back", e)
            }
        }

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
            Log.d(TAG, "Scheduled inexact alarm for $prayerName at $triggerAtMillis")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for $prayerName", e)
        }
    }

    suspend fun rescheduleAll(context: Context) {
        runCatching {
            ServiceLocator.init(context)
            val settingsRepo = ServiceLocator.settingsRepository
            val notificationsEnabled = settingsRepo.notificationsEnabled.first()
            val prayerRemindersEnabled = settingsRepo.prayerRemindersEnabled.first()

            val today = LocalDate.now()
            val tomorrow = today.plusDays(1)

            if (!notificationsEnabled || !prayerRemindersEnabled) {
                cancelAlarmsForDateRange(context, listOf(today, tomorrow))
                return
            }

            val locationMode = settingsRepo.prayerLocationMode.first()
            val manualLat = settingsRepo.prayerManualLatitude.first()
            val manualLon = settingsRepo.prayerManualLongitude.first()
            val method = settingsRepo.prayerCalculationMethod.first()
            val school = settingsRepo.prayerAsrSchool.first().apiId

            val point = if (locationMode == LocationMode.MANUAL && manualLat != null && manualLon != null) {
                GeographicPoint(manualLat, manualLon)
            } else {
                ServiceLocator.locationRepository.obtainLocation().getOrNull()
            }

            val prayerRepo = ServiceLocator.prayerRepository
            val schedules = listOf(today, tomorrow).mapNotNull { date ->
                // Prefer the exact cache entry for the configured location. If
                // the location is momentarily unavailable (e.g. during boot),
                // the most recent cached schedule for that date is still a
                // valid source of prayer times and keeps alarms restored.
                (point?.let { prayerRepo.getCached(date, it, method, school) }
                    ?: prayerRepo.getLatestCached(date))
            }

            if (schedules.isEmpty()) {
                Log.w(TAG, "No cached prayer schedules available; keeping existing alarms")
                return
            }

            scheduleAlarms(
                context = context,
                schedules = schedules,
                notificationsEnabled = notificationsEnabled,
                prayerRemindersEnabled = prayerRemindersEnabled,
            )
        }.onFailure { e ->
            Log.e(TAG, "Error during rescheduleAll", e)
        }
    }

    fun cancelAlarms(context: Context, schedule: DailyPrayerSchedule) {
        cancelAlarmsForDateRange(context, listOf(schedule.date))
    }

    fun cancelAlarmsForDateRange(context: Context, dates: List<LocalDate>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (date in dates) {
            for (prayerName in PrayerName.obligatoryPrayers) {
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = ACTION_PRAYER_ALARM
                    putExtra(EXTRA_PRAYER_NAME, prayerName.name)
                }
                val requestCode = generateRequestCode(date, prayerName.ordinal)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.cancel(pendingIntent)
            }
        }
    }

    /** True when exact alarms may be used on this device/build. */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
    }

    /** System screen where the user grants the "Alarms & reminders" permission. */
    fun exactAlarmSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    internal fun generateRequestCode(date: LocalDate, prayerOrdinal: Int): Int {
        val epochDayPart = (date.toEpochDay() % 100000).toInt()
        return epochDayPart * 10 + prayerOrdinal
    }

    private fun readAdhanFlags(): Map<PrayerName, Boolean> = runCatching {
        runBlocking {
            val repo = ServiceLocator.settingsRepository
            repo.readAdhanFlags()
        }
    }.getOrElse {
        Log.e(TAG, "Unable to read adhan preferences; defaulting every prayer to enabled", it)
        PrayerName.obligatoryPrayers.associateWith { true }
    }

    private suspend fun SettingsRepository.readAdhanFlags(): Map<PrayerName, Boolean> = mapOf(
        PrayerName.FAJR to fajrAdhanEnabled.first(),
        PrayerName.DHUHR to dhuhrAdhanEnabled.first(),
        PrayerName.ASR to asrAdhanEnabled.first(),
        PrayerName.MAGHRIB to maghribAdhanEnabled.first(),
        PrayerName.ISHA to ishaAdhanEnabled.first(),
    )
}
