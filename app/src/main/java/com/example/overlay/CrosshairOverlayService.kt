package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.model.CrosshairConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ceil

class CrosshairOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: CrosshairView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopOverlayAndSelf()
                return START_NOT_STICKY
            }

            ACTION_UPDATE -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopOverlayAndSelf()
                    return START_NOT_STICKY
                }
                if (overlayView != null) {
                    applyConfigToWindow(currentConfig.value)
                }
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        if (!startForegroundSafely()) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }
        attachOrUpdateOverlay(currentConfig.value)
        _isRunning.value = overlayView != null
        return if (overlayView != null) START_STICKY else START_NOT_STICKY
    }

    private fun startForegroundSafely(): Boolean {
        val notification = buildNotification()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start crosshair foreground service", e)
            false
        }
    }

    private fun attachOrUpdateOverlay(config: CrosshairConfig) {
        val wm = windowManager ?: return
        val boxPx = computeOverlayBoxPx(config)

        if (overlayView == null) {
            val view = CrosshairView(this).apply {
                setCrosshairConfig(config)
            }
            val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                boxPx,
                boxPx,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.CENTER
                x = config.offsetXPx
                y = config.offsetYPx
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            try {
                wm.addView(view, params)
                overlayView = view
                layoutParams = params
            } catch (_: Exception) {
                _isRunning.value = false
                stopSelf()
            }
        } else {
            applyConfigToWindow(config)
        }
    }

    private fun applyConfigToWindow(config: CrosshairConfig) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val wm = windowManager ?: return
        val boxPx = computeOverlayBoxPx(config)

        params.width = boxPx
        params.height = boxPx
        params.x = config.offsetXPx
        params.y = config.offsetYPx
        view.setCrosshairConfig(config)

        try {
            wm.updateViewLayout(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Overlay view detached during layout update", e)
            overlayView = null
            layoutParams = null
            _isRunning.value = false
            stopSelf()
        }
    }

    private fun computeOverlayBoxPx(config: CrosshairConfig): Int {
        val density = resources.displayMetrics.density
        // Extra padding guarantees rotated 45° arms and contrast outline are never clipped
        val paddedDp = config.sizeDp * 1.55f + config.thicknessDp * 3f + 24f
        return ceil(paddedDp * density).toInt().coerceAtLeast(48)
    }

    private fun stopOverlayAndSelf() {
        removeOverlayView()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeOverlayView() {
        val view = overlayView
        if (view != null) {
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
                // Already removed
            }
            overlayView = null
            layoutParams = null
        }
    }

    override fun onDestroy() {
        removeOverlayView()
        _isRunning.value = false
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.overlay_notification_text)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, CrosshairOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_crosshair)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.overlay_notification_stop), stopPending)
            .build()
    }

    private class CrosshairView(context: Context) : View(context) {
        private var config: CrosshairConfig = CrosshairConfig()

        fun setCrosshairConfig(newConfig: CrosshairConfig) {
            config = newConfig
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            CrosshairRenderer.drawAndroidCanvas(
                canvas = canvas,
                config = config,
                width = width,
                height = height,
                density = resources.displayMetrics.density,
            )
        }
    }

    companion object {
        private const val TAG = "CrosshairOverlaySvc"
        private const val CHANNEL_ID = "rz_sensi_crosshair_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_START = "com.example.overlay.ACTION_START"
        private const val ACTION_UPDATE = "com.example.overlay.ACTION_UPDATE"
        private const val ACTION_STOP = "com.example.overlay.ACTION_STOP"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _currentConfig = MutableStateFlow(CrosshairConfig())
        val currentConfig: StateFlow<CrosshairConfig> = _currentConfig.asStateFlow()

        fun start(context: Context, config: CrosshairConfig): Boolean {
            _currentConfig.value = config
            val intent = Intent(context, CrosshairOverlayService::class.java).apply {
                action = ACTION_START
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start CrosshairOverlayService", e)
                _isRunning.value = false
                false
            }
        }

        fun updateConfig(context: Context, config: CrosshairConfig) {
            _currentConfig.value = config
            if (_isRunning.value) {
                val intent = Intent(context, CrosshairOverlayService::class.java).apply {
                    action = ACTION_UPDATE
                }
                try {
                    context.startService(intent)
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to send config update to overlay service", e)
                }
            }
        }

        fun stop(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context, CrosshairOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Fallback stopping overlay service", e)
                context.stopService(intent)
                _isRunning.value = false
            }
        }
    }
}
