package dz.techvision.noor.services

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import dz.techvision.noor.MainActivity
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.presentation.common.labelRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AdhanPlaybackService : Service(), AudioManager.OnAudioFocusChangeListener {

    companion object {
        private const val LOG_TAG = "NoorAdhan"
        const val ACTION_PLAY_ADHAN = "dz.techvision.noor.ACTION_PLAY_ADHAN"
        const val ACTION_STOP_ADHAN = "dz.techvision.noor.ACTION_STOP_ADHAN"
        const val ACTION_ADHAN_STATUS = "dz.techvision.noor.ACTION_ADHAN_STATUS"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_REASON = "extra_reason"

        @Volatile
        private var activePlayer: MediaPlayer? = null

        @Volatile
        var isPlaybackActive: Boolean = false
            private set

        /** Replaceable in tests so playback tests do not touch Room/location. */
        internal var upcomingAlarmRescheduler: (suspend (Context) -> Unit)? = { context ->
            PrayerAlarmScheduler.rescheduleAll(context)
        }

        /**
         * Starts playback from the alarm receiver (or manually).
         *
         * Returns false when Android rejects the background foreground-service
         * start instead of throwing into the broadcast receiver. The caller has
         * already posted the prayer reminder, so the time is never silent in
         * the UI even if audio cannot start.
         */
        fun start(context: Context, prayerName: PrayerName): Boolean {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_PRAYER_NAME, prayerName.name)
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to start AdhanPlaybackService for $prayerName", e)
                false
            }
        }

        @Synchronized
        fun stopActivePlayback() {
            Log.d(LOG_TAG, "stopActivePlayback called")
            try {
                activePlayer?.apply {
                    if (isPlaying) {
                        stop()
                        Log.d(LOG_TAG, "MediaPlayer stopped")
                    }
                    release()
                    Log.d(LOG_TAG, "MediaPlayer released")
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Error in stopActivePlayback: ${e.message}", e)
            } finally {
                activePlayer = null
                isPlaybackActive = false
            }
        }
    }

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var currentPrayerName: PrayerName = PrayerName.DHUHR

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(LOG_TAG, "Service onCreate - initializing AdhanPlaybackService")
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val incomingAction = intent?.action
        Log.d(LOG_TAG, "onStartCommand received action=$incomingAction, startId=$startId")

        NotificationChannels.createChannels(this)

        if (incomingAction == ACTION_STOP_ADHAN) {
            Log.d(LOG_TAG, "Received ACTION_STOP_ADHAN - stopping playback and service")
            stopActivePlayback()
            broadcastStatus("STOPPED", "Playback stopped by user")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (incomingAction != ACTION_PLAY_ADHAN) {
            // A null/unknown intent is not a playback request; never start
            // audio (or a foreground notification) for it.
            Log.w(LOG_TAG, "Ignoring unsupported action=$incomingAction")
            stopSelf()
            return START_NOT_STICKY
        }

        val prayerNameStr = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: PrayerName.DHUHR.name
        currentPrayerName = runCatching { PrayerName.valueOf(prayerNameStr) }
            .getOrDefault(PrayerName.DHUHR)
        val prayerLabel = getString(currentPrayerName.labelRes)

        val stopIntent = Intent(this, AdhanPlaybackService::class.java).setAction(ACTION_STOP_ADHAN)
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_PRAYER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_prayer_time_title))
            .setContentText(getString(R.string.notification_prayer_time_text, prayerLabel))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.notification_adhan_stop),
                stopPendingIntent
            )
            .build()

        try {
            startForeground(PrayerNotifications.PLAYBACK_NOTIFICATION_ID, notification)
            Log.d(LOG_TAG, "startForeground initialized with NOTIFICATION_ID=${PrayerNotifications.PLAYBACK_NOTIFICATION_ID}")
        } catch (e: Exception) {
            // Never keep running without the mandatory foreground notification:
            // that is what crashes the process on Android 8+.
            Log.e(LOG_TAG, "Failed to startForeground: ${e.message}", e)
            broadcastStatus("FAILED", "Foreground notification failed: ${e.message}")
            PrayerNotifications.showPrayerTime(this, currentPrayerName)
            stopSelf()
            return START_NOT_STICKY
        }

        // The foreground notification now carries the reminder; the separate
        // high-priority reminder would otherwise duplicate it.
        PrayerNotifications.cancelPrayerTime(this, currentPrayerName)

        stopActivePlayback()
        startAdhanPlayback()

        return START_NOT_STICKY
    }

    private fun startAdhanPlayback() {
        Log.d(LOG_TAG, "Initializing audio resource and playback pipeline...")
        val am = audioManager
        if (am != null) {
            val alarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val musicVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val musicMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            Log.d(LOG_TAG, "Audio stream volumes -> STREAM_ALARM: $alarmVol/$alarmMax, STREAM_MUSIC: $musicVol/$musicMax")
            if (alarmVol == 0) {
                Log.w(LOG_TAG, "WARNING: STREAM_ALARM is muted (volume=0). Adhan audio will be silent unless volume is raised.")
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()

        val focusResult = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(audioAttributes)
                .setOnAudioFocusChangeListener(this)
                .build()
            audioFocusRequest = focusRequest
            am?.requestAudioFocus(focusRequest) ?: AudioManager.AUDIOFOCUS_REQUEST_FAILED
        } else {
            @Suppress("DEPRECATION")
            am?.requestAudioFocus(this, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                ?: AudioManager.AUDIOFOCUS_REQUEST_FAILED
        }
        Log.d(LOG_TAG, "Audio focus request result: $focusResult")

        var player: MediaPlayer? = null
        try {
            val afd = resources.openRawResourceFd(R.raw.adhan)
            if (afd == null) {
                throw IllegalStateException("R.raw.adhan is not available as a file descriptor")
            }

            Log.d(LOG_TAG, "Opened R.raw.adhan descriptor successfully, size=${afd.length} bytes")

            player = MediaPlayer()
            player.setAudioAttributes(audioAttributes)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.setVolume(1.0f, 1.0f)
            attachPlayerListeners(player)

            Log.d(LOG_TAG, "Preparing MediaPlayer...")
            player.prepare()
            Log.d(LOG_TAG, "MediaPlayer prepared. Starting playback...")
            player.start()
            activePlayer = player
            isPlaybackActive = true
            Log.d(LOG_TAG, "MediaPlayer start() called. Playback is active.")
            broadcastStatus("STARTED", "Playback started")
            rescheduleUpcomingAlarms()
        } catch (e: Exception) {
            player?.let { releasePlayer(it) }
            handlePlaybackFailure("Playback failed: ${e.javaClass.simpleName} - ${e.message}", e)
        }
    }

    private fun attachPlayerListeners(player: MediaPlayer) {
        player.setOnCompletionListener { mp ->
            Log.d(LOG_TAG, "Adhan playback completed successfully")
            isPlaybackActive = false
            broadcastStatus("COMPLETED", "Playback completed")
            releasePlayer(mp)
            abandonAudioFocus()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        player.setOnErrorListener { mp, what, extra ->
            handlePlaybackFailure("MediaPlayer onError: what=$what, extra=$extra", null)
            true
        }
    }

    private fun handlePlaybackFailure(reason: String, error: Throwable?) {
        Log.e(LOG_TAG, reason, error)
        isPlaybackActive = false
        stopActivePlayback()
        broadcastStatus("FAILED", reason)
        abandonAudioFocus()
        // The alarm's job is still to tell the user that the prayer time has
        // arrived, even when the audio pipeline fails.
        PrayerNotifications.showPrayerTime(this, currentPrayerName)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayer(mp: MediaPlayer) {
        try {
            mp.release()
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Error releasing MediaPlayer: ${e.message}", e)
        }
        if (activePlayer == mp) {
            activePlayer = null
        }
    }

    /**
     * After a prayer fires, tomorrow's alarms (and any remaining prayer today)
     * must be in place even if the app is never opened again. The foreground
     * service gives this work enough lifetime to finish.
     */
    private fun rescheduleUpcomingAlarms() {
        val reschedule = upcomingAlarmRescheduler ?: return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { reschedule(this@AdhanPlaybackService) }
                .onFailure { Log.e(LOG_TAG, "Failed to reschedule upcoming prayer alarms", it) }
        }
    }

    private fun broadcastStatus(status: String, reason: String) {
        try {
            val intent = Intent(ACTION_ADHAN_STATUS).apply {
                putExtra(EXTRA_STATUS, status)
                putExtra(EXTRA_REASON, reason)
                setPackage(packageName)
            }
            sendBroadcast(intent)
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Failed to send status broadcast: ${e.message}", e)
        }
    }

    override fun onAudioFocusChange(focusChange: Int) {
        Log.d(LOG_TAG, "onAudioFocusChange: $focusChange")
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                try {
                    activePlayer?.let {
                        if (it.isPlaying) {
                            it.pause()
                            Log.d(LOG_TAG, "MediaPlayer paused on focus loss")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Error handling focus loss: ${e.message}", e)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try {
                    activePlayer?.setVolume(0.2f, 0.2f)
                    Log.d(LOG_TAG, "MediaPlayer volume ducked to 0.2")
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Error ducking volume: ${e.message}", e)
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    activePlayer?.let {
                        it.setVolume(1.0f, 1.0f)
                        if (!it.isPlaying) {
                            it.start()
                            Log.d(LOG_TAG, "MediaPlayer resumed on focus gain")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Error restoring volume / starting on focus gain: ${e.message}", e)
                }
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(this)
            }
            Log.d(LOG_TAG, "Abandoned audio focus")
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Error abandoning audio focus: ${e.message}", e)
        }
    }

    override fun onDestroy() {
        Log.d(LOG_TAG, "Service onDestroy - shutting down AdhanPlaybackService")
        stopActivePlayback()
        abandonAudioFocus()
        super.onDestroy()
    }
}
