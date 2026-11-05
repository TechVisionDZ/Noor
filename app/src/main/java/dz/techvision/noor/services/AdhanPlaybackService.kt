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

class AdhanPlaybackService : Service(), AudioManager.OnAudioFocusChangeListener {

    companion object {
        private const val LOG_TAG = "NoorAdhan"
        const val ACTION_PLAY_ADHAN = "dz.techvision.noor.ACTION_PLAY_ADHAN"
        const val ACTION_STOP_ADHAN = "dz.techvision.noor.ACTION_STOP_ADHAN"
        const val ACTION_ADHAN_STATUS = "dz.techvision.noor.ACTION_ADHAN_STATUS"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_REASON = "extra_reason"
        private const val NOTIFICATION_ID = 2000

        @Volatile
        private var activePlayer: MediaPlayer? = null

        @Volatile
        var isPlaybackActive: Boolean = false
            private set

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

        val prayerNameStr = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: PrayerName.DHUHR.name
        val prayerName = runCatching { PrayerName.valueOf(prayerNameStr) }.getOrDefault(PrayerName.DHUHR)
        val prayerLabel = getString(prayerName.labelRes)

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
            .setContentTitle(getString(R.string.home_greeting))
            .setContentText("حان الآن وقت صلاة $prayerLabel")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "إيقاف الأذان / Stop",
                stopPendingIntent
            )
            .build()

        try {
            startForeground(NOTIFICATION_ID, notification)
            Log.d(LOG_TAG, "startForeground initialized with NOTIFICATION_ID=$NOTIFICATION_ID")
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Failed to startForeground: ${e.message}", e)
        }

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

        try {
            val afd = resources.openRawResourceFd(R.raw.adhan)
            if (afd == null) {
                val errorMsg = "Resource R.raw.adhan not found or openRawResourceFd returned null"
                Log.e(LOG_TAG, errorMsg)
                broadcastStatus("FAILED", errorMsg)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return
            }

            Log.d(LOG_TAG, "Opened R.raw.adhan descriptor successfully, size=${afd.length} bytes")

            val player = MediaPlayer()
            player.setAudioAttributes(audioAttributes)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.setVolume(1.0f, 1.0f)

            player.setOnCompletionListener { mp ->
                Log.d(LOG_TAG, "Adhan playback completed successfully")
                isPlaybackActive = false
                broadcastStatus("COMPLETED", "Playback completed")
                try {
                    mp.release()
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Error releasing MediaPlayer on completion: ${e.message}", e)
                }
                if (activePlayer == mp) {
                    activePlayer = null
                }
                abandonAudioFocus()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            player.setOnErrorListener { mp, what, extra ->
                val errorMsg = "MediaPlayer onError: what=$what, extra=$extra"
                Log.e(LOG_TAG, errorMsg)
                isPlaybackActive = false
                broadcastStatus("FAILED", errorMsg)
                try {
                    mp.release()
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Error releasing MediaPlayer on error: ${e.message}", e)
                }
                if (activePlayer == mp) {
                    activePlayer = null
                }
                abandonAudioFocus()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                true
            }

            Log.d(LOG_TAG, "Preparing MediaPlayer...")
            player.prepare()
            Log.d(LOG_TAG, "MediaPlayer prepared. Starting playback...")
            player.start()
            activePlayer = player
            isPlaybackActive = true
            Log.d(LOG_TAG, "MediaPlayer start() called. Playback is active.")
            broadcastStatus("STARTED", "Playback started")

        } catch (e: Exception) {
            val failureReason = "Playback failed: ${e.javaClass.simpleName} - ${e.message}"
            Log.e(LOG_TAG, failureReason, e)
            isPlaybackActive = false
            broadcastStatus("FAILED", failureReason)
            abandonAudioFocus()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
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
