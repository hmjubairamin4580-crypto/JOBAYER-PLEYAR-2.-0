package com.jobayer.jmplayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class FloatingPlayerService : Service() {
    companion object {
        const val ACTION_PLAY = "jm.play"
        const val ACTION_SHOW = "jm.show"
        const val ACTION_PAUSE = "jm.pause"
        const val ACTION_CLOSE = "jm.close"
        const val EXTRA_URI = "uri"
        const val EXTRA_VIDEO = "video"
        const val EXTRA_NAME = "name"
        private const val CHANNEL = "jm_player_channel"
        private const val NOTIFICATION_ID = 71
    }

    private lateinit var wm: WindowManager
    private var panel: View? = null
    private var playerView: PlayerView? = null
    private var player: ExoPlayer? = null
    private var video = false
    private var mediaName = "JM Pleyar"

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        startForeground(NOTIFICATION_ID, notification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val uriText = intent.getStringExtra(EXTRA_URI)
                video = intent.getBooleanExtra(EXTRA_VIDEO, false)
                mediaName = intent.getStringExtra(EXTRA_NAME) ?: "JM Pleyar"
                if (uriText != null) play(Uri.parse(uriText))
            }
            ACTION_SHOW -> showPanel()
            ACTION_PAUSE -> player?.pause()
            ACTION_CLOSE -> {
                removePanel()
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun play(uri: Uri) {
        if (player == null) player = ExoPlayer.Builder(this).build()
        player?.setMediaItem(MediaItem.fromUri(uri))
        player?.prepare()
        player?.play()
        playerView?.player = player
        if (panel != null) showPanel()
    }

    private fun showPanel() {
        if (!android.provider.Settings.canDrawOverlays(this)) return
        if (panel != null) {
            panel?.visibility = View.VISIBLE
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.rgb(13, 20, 42))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "⠿  👑 JOBAYER PLAYER"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.CYAN)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        top.addView(title)
        top.addView(smallButton("—") { panel?.visibility = View.GONE })
        top.addView(smallButton("×") { removePanel() })
        root.addView(top)

        val name = TextView(this).apply {
            text = mediaName
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(2, 10, 2, 8)
        }
        root.addView(name)

        val pv = PlayerView(this).apply {
            useController = true
            player = this@FloatingPlayerService.player
            visibility = if (video) View.VISIBLE else View.GONE
        }
        playerView = pv
        root.addView(pv, LinearLayout.LayoutParams(-1, if (video) 165 else 1))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(smallButton("▶ / Ⅱ") {
            val p = player ?: return@smallButton
            if (p.isPlaying) p.pause() else p.play()
        })
        controls.addView(smallButton("✕") { removePanel() })
        root.addView(controls)

        val params = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.88f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 100
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        top.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    try { wm.updateViewLayout(root, params) } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }

        panel = root
        try {
            wm.addView(root, params)
        } catch (_: Exception) {
            panel = null
        }
    }

    private fun smallButton(text: String, action: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(30, 54, 91))
            setOnClickListener { action() }
        }

    private fun removePanel() {
        panel?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        panel = null
        playerView = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL, "JM Pleyar playback",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL)
                .setContentTitle("JM Pleyar")
                .setContentText("Media playback service running")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(open)
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("JM Pleyar")
                .setContentText("Media playback service running")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(open)
                .setOngoing(true)
                .build()
        }
    }

    override fun onDestroy() {
        removePanel()
        player?.release()
        player = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
