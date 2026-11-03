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
import androidx.core.app.NotificationCompat
import dz.techvision.noor.MainActivity
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.PrayerName
import dz.techvision.noor.presentation.common.labelRes

class AdhanPlaybackService : Service(), AudioManager.OnAudioFocusChangeListener {

    companion object {
        const val ACTION_PLAY_ADHAN = "dz.techvision.noor.ACTION_PLAY_ADHAN"
        const val ACTION_STOP_ADHAN = "dz.techvision.noor.ACTION_STOP_ADHAN"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        private const val NOTIFICATION_ID = 2000

        @Volatile
        private var activePlayer: MediaPlayer? = null

        @Synchronized
        fun stopActivePlayback() {
            runCatching {
                activePlayer?.apply {
                    if (isPlaying) stop()
                    release()
                }
            }
            activePlayer = null
        }
    }

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val incomingAction = intent?.action
        if (incomingAction == ACTION_STOP_ADHAN) {
            stopActivePlayback()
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

        startForeground(NOTIFICATION_ID, notification)

        // Duplicate playback protection: stop any active player session first
        stopActivePlayback()

        requestAudioFocusAndPlay()

        return START_NOT_STICKY
    }

    private fun requestAudioFocusAndPlay() {
        val am = audioManager
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(audioAttributes)
                .setOnAudioFocusChangeListener(this)
                .build()
            audioFocusRequest = focusRequest
            am?.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            am?.requestAudioFocus(this, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }

        runCatching {
            val player = MediaPlayer.create(this, R.raw.adhan).apply {
                setAudioAttributes(audioAttributes)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activePlayer == mp) {
                        activePlayer = null
                    }
                    abandonAudioFocus()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (activePlayer == mp) {
                        activePlayer = null
                    }
                    abandonAudioFocus()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    true
                }
                start()
            }
            activePlayer = player
        }.onFailure {
            abandonAudioFocus()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                runCatching {
                    activePlayer?.let {
                        if (it.isPlaying) {
                            it.pause()
                        }
                    }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching {
                    activePlayer?.setVolume(0.2f, 0.2f)
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching {
                    activePlayer?.let {
                        it.setVolume(1.0f, 1.0f)
                        if (!it.isPlaying) {
                            it.start()
                        }
                    }
                }
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(this)
        }
    }

    override fun onDestroy() {
        stopActivePlayback()
        abandonAudioFocus()
        super.onDestroy()
    }
}
