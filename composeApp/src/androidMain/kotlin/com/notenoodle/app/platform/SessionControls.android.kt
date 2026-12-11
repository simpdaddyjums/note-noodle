package com.notenoodle.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.notenoodle.app.MainActivity
import com.notenoodle.app.R

actual object SessionControls {
    internal var title = ""
    internal var detail = ""
    internal var paused = false
    internal var onPauseToggle: (() -> Unit)? = null
    internal var onEnd: (() -> Unit)? = null

    actual fun show(title: String, detail: String, paused: Boolean, onPauseToggle: () -> Unit, onEnd: () -> Unit) {
        this.title = title; this.detail = detail; this.paused = paused
        this.onPauseToggle = onPauseToggle; this.onEnd = onEnd
        val running = AutoSessionService.instance
        if (running != null) running.refresh()
        else runCatching { ContextCompat.startForegroundService(AppContext.context, Intent(AppContext.context, AutoSessionService::class.java)) }
    }

    actual fun hide() {
        onPauseToggle = null; onEnd = null
        AppContext.context.stopService(Intent(AppContext.context, AutoSessionService::class.java))
    }
}

/**
 * Keeps an Auto mode session going while the phone is locked or another app is open, and shows its
 * Pause and End buttons in the notification shade and on the lock screen.
 */
class AutoSessionService : Service() {
    private lateinit var session: MediaSession

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Auto mode", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Pause or end an Auto mode session without opening the app"
                setShowBadge(false)
            },
        )
        session = MediaSession(this, "AutoMode").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { if (SessionControls.paused) SessionControls.onPauseToggle?.invoke() }
                override fun onPause() { if (!SessionControls.paused) SessionControls.onPauseToggle?.invoke() }
                override fun onStop() { SessionControls.onEnd?.invoke() }
                override fun onCustomAction(action: String, extras: android.os.Bundle?) { if (action == ACTION_END) SessionControls.onEnd?.invoke() }
            })
            isActive = true
        }
        refresh()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> SessionControls.onPauseToggle?.invoke()
            ACTION_END -> SessionControls.onEnd?.invoke()
        }
        refresh()
        return START_NOT_STICKY
    }

    /** Puts the current title, detail and paused state on the notification and the media controls. */
    fun refresh() {
        val paused = SessionControls.paused
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, SessionControls.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, SessionControls.detail)
                .build(),
        )
        session.setPlaybackState(
            PlaybackState.Builder()
                .setState(if (paused) PlaybackState.STATE_PAUSED else PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, if (paused) 0f else 1f)
                .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP)
                .addCustomAction(PlaybackState.CustomAction.Builder(ACTION_END, "End", R.drawable.ic_notif_end).build())
                .build(),
        )

        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun action(name: String, icon: Int, label: String) = Notification.Action.Builder(
            Icon.createWithResource(this, icon), label,
            PendingIntent.getService(this, name.hashCode(), Intent(this, AutoSessionService::class.java).setAction(name), PendingIntent.FLAG_IMMUTABLE),
        ).build()

        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(SessionControls.title)
            .setContentText(SessionControls.detail)
            .setContentIntent(open)
            .setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(if (paused) action(ACTION_TOGGLE, R.drawable.ic_notif_play, "Resume") else action(ACTION_TOGGLE, R.drawable.ic_notif_pause, "Pause"))
            .addAction(action(ACTION_END, R.drawable.ic_notif_end, "End"))
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1))
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    override fun onDestroy() {
        instance = null
        session.release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        @Volatile internal var instance: AutoSessionService? = null
        private const val CHANNEL = "auto"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_TOGGLE = "com.notenoodle.app.AUTO_TOGGLE"
        private const val ACTION_END = "com.notenoodle.app.AUTO_END"
    }
}
