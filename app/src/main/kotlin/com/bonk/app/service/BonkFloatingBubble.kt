package com.bonk.app.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.bonk.app.ui.theme.BonkTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.roundToInt

data class BubbleState(
    val isVisible: Boolean = false,
    val elapsedSeconds: Int = 0,
    val targetSeconds: Int = 300
)

private data class ScreenMetrics(
    val width: Int,
    val height: Int,
    val statusBar: Int,
    val navBar: Int
)

object BonkFloatingBubble : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private const val TAG = "BonkFloatingBubble"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var snapAnimator: ValueAnimator? = null

    private val _bubbleState = MutableStateFlow(BubbleState())
    val bubbleState = _bubbleState.asStateFlow()

    private var isInitialized = false

    fun init(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            if (isInitialized) return@post
            savedStateRegistryController.performRestore(Bundle())
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            isInitialized = true
        }
    }

    fun update(context: Context, elapsedSeconds: Int, targetSeconds: Int) {
        _bubbleState.value = BubbleState(
            isVisible = true,
            elapsedSeconds = elapsedSeconds,
            targetSeconds = targetSeconds
        )

        mainHandler.post {
            if (composeView == null) {
                showOnMainThread(context)
            }
        }
    }

    fun show(context: Context) {
        mainHandler.post {
            showOnMainThread(context)
        }
    }

    private fun getScreenMetrics(context: Context, wm: WindowManager): ScreenMetrics {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = wm.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            val bounds = metrics.bounds
            ScreenMetrics(
                width = bounds.width(),
                height = bounds.height(),
                statusBar = insets.top.coerceAtLeast(80),
                navBar = insets.bottom.coerceAtLeast(80)
            )
        } else {
            val displayMetrics = context.resources.displayMetrics
            ScreenMetrics(
                width = displayMetrics.widthPixels,
                height = displayMetrics.heightPixels,
                statusBar = 80,
                navBar = 100
            )
        }
    }

    private fun showOnMainThread(context: Context) {
        val appContext = context.applicationContext
        if (!Settings.canDrawOverlays(appContext)) return
        if (composeView != null) return

        if (!isInitialized) {
            savedStateRegistryController.performRestore(Bundle())
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            isInitialized = true
        }

        try {
            val wm = windowManager ?: return
            val screenMetrics = getScreenMetrics(appContext, wm)

            val edgeMargin = 28
            val initialX = screenMetrics.width - 240
            val initialY = (screenMetrics.statusBar + 180).coerceAtMost(screenMetrics.height / 3)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = initialX
                y = initialY
            }
            windowParams = params

            val view = ComposeView(appContext).apply {
                setViewTreeLifecycleOwner(this@BonkFloatingBubble)
                setViewTreeViewModelStoreOwner(this@BonkFloatingBubble)
                setViewTreeSavedStateRegistryOwner(this@BonkFloatingBubble)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)

                setContent {
                    val state by bubbleState.collectAsState()
                    if (state.isVisible) {
                        BonkTheme(darkTheme = true) {
                            val minutes = state.elapsedSeconds / 60
                            val seconds = state.elapsedSeconds % 60
                            val timeText = String.format("%02d:%02d", minutes, seconds)

                            // Crisp flat pill shape without rectangular canvas shadows
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF1B1D21))
                                    .border(
                                        width = 1.dp,
                                        color = Color(0xFF363B44),
                                        shape = CircleShape
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "⏱",
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = timeText,
                                        color = Color(0xFFF1F3F5),
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Zero-latency native touch listener with magnetic edge-snapping physics
            var touchDownRawX = 0f
            var touchDownRawY = 0f
            var windowStartX = 0
            var windowStartY = 0
            var isDragging = false
            val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

            view.setOnTouchListener { v, event ->
                val metrics = getScreenMetrics(context, wm)
                val bubbleWidth = v.width.coerceAtLeast(1)
                val bubbleHeight = v.height.coerceAtLeast(1)

                val minX = 0
                val maxX = metrics.width - bubbleWidth
                val minY = metrics.statusBar + 12
                val maxY = metrics.height - bubbleHeight - metrics.navBar - 12

                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        snapAnimator?.cancel()
                        windowStartX = params.x
                        windowStartY = params.y
                        touchDownRawX = event.rawX
                        touchDownRawY = event.rawY
                        isDragging = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - touchDownRawX
                        val dy = event.rawY - touchDownRawY

                        if (!isDragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                            isDragging = true
                        }

                        if (isDragging) {
                            params.x = (windowStartX + dx.roundToInt()).coerceIn(minX, maxX)
                            params.y = (windowStartY + dy.roundToInt()).coerceIn(minY, maxY)
                            try {
                                wm.updateViewLayout(v, params)
                            } catch (_: Exception) {}
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (isDragging) {
                            val edgePadding = 24
                            val leftTargetX = edgePadding
                            val rightTargetX = (metrics.width - bubbleWidth - edgePadding).coerceAtLeast(0)

                            val bubbleCenterX = params.x + (bubbleWidth / 2)
                            val targetX = if (bubbleCenterX < metrics.width / 2) leftTargetX else rightTargetX

                            snapAnimator?.cancel()
                            snapAnimator = ValueAnimator.ofInt(params.x, targetX).apply {
                                duration = 250L
                                interpolator = DecelerateInterpolator(1.6f)
                                addUpdateListener { anim ->
                                    params.x = anim.animatedValue as Int
                                    try {
                                        wm.updateViewLayout(v, params)
                                    } catch (_: Exception) {}
                                }
                                start()
                            }
                        }
                        true
                    }
                    else -> false
                }
            }

            wm.addView(view, params)
            composeView = view
            Log.i(TAG, "Floating timer bubble attached successfully with edge-snapping physics")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show floating bubble: ${e.message}", e)
        }
    }

    fun hide(context: Context) {
        _bubbleState.value = _bubbleState.value.copy(isVisible = false)
        mainHandler.post {
            snapAnimator?.cancel()
            snapAnimator = null
            composeView?.let { view ->
                try {
                    if (view.isAttachedToWindow) {
                        windowManager?.removeView(view)
                        Log.i(TAG, "Floating timer bubble detached")
                    } else {
                        Log.d(TAG, "Floating timer bubble already detached from window")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error removing bubble: ${e.message}", e)
                }
            }
            composeView = null
        }
    }
}
