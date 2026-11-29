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
                if (scaleInProgress) return false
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

            override fun onFling(
                start: MotionEvent?,
                end: MotionEvent?,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (scaleInProgress || start == null || end == null) return false
                val dx = end.x - start.x
                val dy = end.y - start.y
                if (abs(dx) < minSwipe || abs(dx) < abs(dy) * 1.25f ||
                    abs(velocityX) < minVelocity) return false
                if (dx < 0) actions.next() else actions.previous()
                return true
            }
        }
    )

    init {
        view.setOnTouchListener(this)
    }

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        // Preserve native SDL/KiriKiri touch handling.
        return false
    }
}
