package com.hitoya.renplay.runtime.host

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Gestur tanpa tombol di layar game:
 *  - ketuk biasa / geser  -> diteruskan ke game (SDL) seperti biasa
 *  - tahan satu jari      -> skip selama ditahan (sentuhan itu TIDAK diteruskan ke game,
 *                            jadi melepas jari tidak ikut memilih tombol/pilihan di bawahnya)
 *  - ketuk dua jari       -> buka/tutup menu cheat
 *
 * Sentuhan pertama ditahan sebentar sampai jelas jenisnya (ketuk, geser, tahan, atau dua jari).
 */
class TouchGestures(
    context: Context,
    private val forward: (MotionEvent) -> Boolean,
    private val holdEnabled: () -> Boolean,
    private val holdMs: () -> Long,
    private val onHoldStart: () -> Unit,
    private val onHoldEnd: () -> Unit,
    private val onTwoFingerTap: () -> Unit,
) {
    private enum class State { IDLE, PENDING, FORWARD, HOLD, MULTI }

    private var state = State.IDLE
    private var down: MotionEvent? = null
    private var downX = 0f
    private var downY = 0f
    private val slop = ViewConfiguration.get(context).scaledTouchSlop * 1.5f
    private val handler = Handler(Looper.getMainLooper())

    private var multiStart = 0L
    private var multiMoved = false
    private var multiMax = 0
    private val startX = FloatArray(2)
    private val startY = FloatArray(2)

    private val holdRunnable = Runnable {
        if (state == State.PENDING) {
            state = State.HOLD
            down?.recycle()
            down = null
            onHoldStart()
        }
    }

    fun onTouch(ev: MotionEvent): Boolean = when (state) {
        State.IDLE -> idle(ev)
        State.PENDING -> pending(ev)
        State.FORWARD -> forwarding(ev)
        State.HOLD -> holding(ev)
        State.MULTI -> multi(ev)
    }

    /** Batalkan gestur yang sedang berjalan (mis. aplikasi di-pause). */
    fun reset() {
        handler.removeCallbacks(holdRunnable)
        down?.recycle()
        down = null
        if (state == State.HOLD) onHoldEnd()
        state = State.IDLE
    }

    private fun idle(ev: MotionEvent): Boolean {
        if (ev.actionMasked != MotionEvent.ACTION_DOWN) return forward(ev)
        down = MotionEvent.obtain(ev)
        downX = ev.x
        downY = ev.y
        state = State.PENDING
        if (holdEnabled()) handler.postDelayed(holdRunnable, holdMs())
        return true
    }

    private fun flushDown() {
        down?.let {
            forward(it)
            it.recycle()
        }
        down = null
    }

    private fun pending(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (hypot(ev.x - downX, ev.y - downY) > slop) {
                    handler.removeCallbacks(holdRunnable)
                    flushDown()
                    state = State.FORWARD
                    return forward(ev)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(holdRunnable)
                flushDown()
                state = State.IDLE
                return forward(ev)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                handler.removeCallbacks(holdRunnable)
                down?.recycle()
                down = null
                state = State.MULTI
                multiStart = ev.eventTime
                multiMoved = false
                multiMax = ev.pointerCount
                for (i in 0 until min(2, ev.pointerCount)) {
                    startX[i] = ev.getX(i)
                    startY[i] = ev.getY(i)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(holdRunnable)
                down?.recycle()
                down = null
                state = State.IDLE
                return true
            }
        }
        return true
    }

    private fun forwarding(ev: MotionEvent): Boolean {
        val r = forward(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) state = State.IDLE
        return r
    }

    private fun holding(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            state = State.IDLE
            onHoldEnd()
        }
        return true
    }

    private fun multi(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> multiMax = max(multiMax, ev.pointerCount)
            MotionEvent.ACTION_MOVE -> if (!multiMoved) {
                for (i in 0 until min(2, ev.pointerCount)) {
                    if (hypot(ev.getX(i) - startX[i], ev.getY(i) - startY[i]) > slop * 1.5f) multiMoved = true
                }
            }
            MotionEvent.ACTION_UP -> {
                val isTap = !multiMoved && multiMax == 2 && ev.eventTime - multiStart < 400
                state = State.IDLE
                if (isTap) onTwoFingerTap()
            }
            MotionEvent.ACTION_CANCEL -> state = State.IDLE
        }
        return true
    }
}
