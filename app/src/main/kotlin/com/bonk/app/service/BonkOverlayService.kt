package com.bonk.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.bonk.app.detector.DetectedPlatform
import com.bonk.app.ui.overlay.TakeoverScreen

class BonkOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    companion object {
        private const val TAG = "BonkOverlayService"
        const val ACTION_SHOW = "com.bonk.app.action.SHOW_OVERLAY"
        const val ACTION_HIDE = "com.bonk.app.action.HIDE_OVERLAY"

        const val EXTRA_PLATFORM = "extra_platform"
        const val EXTRA_ELAPSED_MINUTES = "extra_elapsed_minutes"

        fun show(context: Context, platform: DetectedPlatform, elapsedMinutes: Int) {
            val intent = Intent(context, BonkOverlayService::class.java).apply {
                action = ACTION_SHOW
                putExtra(EXTRA_PLATFORM, platform.name)
                putExtra(EXTRA_ELAPSED_MINUTES, elapsedMinutes)
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start BonkOverlayService: ${e.message}", e)
            }
        }

        fun hide(context: Context) {
            val intent = Intent(context, BonkOverlayService::class.java).apply {
                action = ACTION_HIDE
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop/hide BonkOverlayService: ${e.message}", e)
            }
        }
    }

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null

    // Lifecycle requirements for Jetpack Compose inside WindowManager
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(Bundle())
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> {
                val platformName = intent.getStringExtra(EXTRA_PLATFORM) ?: DetectedPlatform.YOUTUBE_SHORTS.name
                val platform = try {
                    DetectedPlatform.valueOf(platformName)
                } catch (e: Exception) {
                    DetectedPlatform.YOUTUBE_SHORTS
                }
                val elapsed = intent.getIntExtra(EXTRA_ELAPSED_MINUTES, 5)
                showOverlay(platform, elapsed)
            }
            ACTION_HIDE -> {
                hideOverlay()
            }
        }
        return START_NOT_STICKY
    }

    private fun showOverlay(platform: DetectedPlatform, elapsedMinutes: Int) {
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Cannot show overlay: SYSTEM_ALERT_WINDOW permission not granted")
            return
        }

        if (composeView != null) {
            hideOverlay()
        }

        try {
            val wm = windowManager ?: return

            @Suppress("DEPRECATION")
            val windowFlags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_FULLSCREEN

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                windowFlags,
                PixelFormat.TRANSLUCENT
            )

            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@BonkOverlayService)
                setViewTreeViewModelStoreOwner(this@BonkOverlayService)
                setViewTreeSavedStateRegistryOwner(this@BonkOverlayService)

                setContent {
                    TakeoverScreen(
                        platform = platform,
                        elapsedMinutes = elapsedMinutes,
                        initialSnoozeMinutes = 5,
                        onSnooze = { minutes ->
                            BonkAccessibilityService.instance?.sessionTracker?.snooze(minutes)
                            hideOverlay()
                        },
                        onExitApp = {
                            BonkAccessibilityService.instance?.sessionTracker?.exitApp()
                            hideOverlay()
                        }
                    )
                }
            }

            wm.addView(view, params)
            composeView = view
            Log.i(TAG, "Takeover overlay displayed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error displaying overlay: ${e.message}", e)
        }
    }

    private fun hideOverlay() {
        composeView?.let { view ->
            try {
                if (view.isAttachedToWindow) {
                    windowManager?.removeView(view)
                    Log.i(TAG, "Takeover overlay removed")
                } else {
                    Log.d(TAG, "Takeover overlay already detached")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error removing overlay: ${e.message}", e)
            }
        }
        composeView = null
    }

    override fun onDestroy() {
        hideOverlay()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
