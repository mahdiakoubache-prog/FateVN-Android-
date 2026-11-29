package com.fatevn.android.input

import android.view.MotionEvent
import android.view.View
import android.view.GestureDetector
import android.view.ScaleGestureDetector
import kotlin.math.abs

/**
 * Optional, non-consuming touch recognizer for a visual-novel surface.
 *
 * Attach to the engine's content view. Returning false keeps the original touch stream
 * available to SDL/KiriKiri; callbacks are navigation hints, not replacements for game input.
 */
class ReaderTouchController(
    view: View,
    private val actions: Actions,
    private val swipeDistanceDp: Float = 72f,
    private val swipeVelocityDp: Float = 450f
) : View.OnTouchListener {

    interface Actions {
        fun previous()
        fun next()
        fun toggleQuickMenu()
        fun toggleReaderChrome()
        fun onZoomChanged(scaleFactor: Float)
    }

    private val density = view.resources.displayMetrics.density
    private val minSwipe = swipeDistanceDp * density
    private val minVelocity = swipeVelocityDp * density
    private var scaleInProgress = false
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var suppressTap = false

    private val scaleDetector = ScaleGestureDetector(
        view.context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                scaleInProgress = true
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                actions.onZoomChanged(detector.scaleFactor)
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                scaleInProgress = false
            }
        }
    )

    private val gestureDetector = GestureDetector(
        view.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(event: MotionEvent): Boolean {
                if (scaleInProgress || suppressTap) return false
                when {
                    event.x < view.width * 0.28f -> actions.previous()
                    event.x > view.width * 0.72f -> actions.next()
                    else -> actions.toggleReaderChrome()
                }
                return true
            }

            override fun onLongPress(event: MotionEvent) {
                if (!scaleInProgress) actions.toggleQuickMenu()
            }

        }
    )

    init {
        view.setOnTouchListener(this)
    }

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downTime = event.eventTime
                suppressTap = false
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - downX
                val dy = event.y - downY
                val elapsedMs = (event.eventTime - downTime).coerceAtLeast(1L)
                val velocityX = abs(dx) * 1000f / elapsedMs
                if (!scaleInProgress && abs(dx) >= minSwipe &&
                    abs(dx) >= abs(dy) * 1.25f && velocityX >= minVelocity) {
                    suppressTap = true
                    if (dx < 0) actions.next() else actions.previous()
                }
            }
            MotionEvent.ACTION_CANCEL -> suppressTap = false
        }
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        // Preserve native SDL/KiriKiri touch handling.
        return false
    }
}
