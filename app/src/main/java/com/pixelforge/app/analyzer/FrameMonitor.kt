package com.pixelforge.app.analyzer

import android.view.Choreographer

data class FrameStats(
    val fps: Double,
    val avgFrameMs: Double,
    val slowFrames: Int,
    val samples: Int
)

// Mengukur frame time HANYA untuk aplikasi PIXELFORGE sendiri.
// FPS game lain tidak bisa dibaca dari aplikasi biasa.
class FrameMonitor : Choreographer.FrameCallback {

    private val choreographer = Choreographer.getInstance()
    private val intervals = DoubleArray(SAMPLE_SIZE)
    private var count = 0
    private var lastNanos = 0L
    private var running = false

    fun start() {
        if (running) return
        running = true
        lastNanos = 0L
        choreographer.postFrameCallback(this)
    }

    fun stop() {
        running = false
        choreographer.removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (lastNanos != 0L) {
            val ms = (frameTimeNanos - lastNanos) / 1_000_000.0
            intervals[count % SAMPLE_SIZE] = ms
            count++
        }
        lastNanos = frameTimeNanos
        choreographer.postFrameCallback(this)
    }

    fun report(): FrameStats? {
        val n = minOf(count, SAMPLE_SIZE)
        if (n == 0) return null
        val slice = intervals.take(n)
        val avg = slice.average()
        val fps = if (avg > 0) 1000.0 / avg else 0.0
        val slow = slice.count { it > SLOW_FRAME_MS }
        return FrameStats(fps, avg, slow, n)
    }

    companion object {
        private const val SAMPLE_SIZE = 60
        private const val SLOW_FRAME_MS = 33.4
    }
}
