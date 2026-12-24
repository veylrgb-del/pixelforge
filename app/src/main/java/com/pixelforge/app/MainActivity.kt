package com.pixelforge.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.pixelforge.app.analyzer.DeviceAnalyzer
import com.pixelforge.app.analyzer.DeviceSnapshot
import com.pixelforge.app.analyzer.FrameMonitor
import com.pixelforge.app.analyzer.FrameStats
import com.pixelforge.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val frameMonitor = FrameMonitor()
    private val handler = Handler(Looper.getMainLooper())
    private val refreshTask = object : Runnable {
        override fun run() {
            renderDashboard()
            handler.postDelayed(this, REFRESH_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.textStatus.text = getString(R.string.status_ready)
        binding.btnGames.setOnClickListener {
            startActivity(Intent(this, GameLibraryActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        frameMonitor.start()
        handler.post(refreshTask)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshTask)
        frameMonitor.stop()
        super.onPause()
    }

    private fun renderDashboard() {
        val snapshot = DeviceAnalyzer.snapshot(this)
        val frames = frameMonitor.report()
        binding.textDashboard.text = buildDashboard(snapshot, frames)
    }

    private fun buildDashboard(s: DeviceSnapshot, f: FrameStats?): String = buildString {
        appendLine("== PERANGKAT ==")
        appendLine("Model     : ${s.manufacturer} ${s.model}")
        appendLine("Android   : ${s.androidVersion} (API ${s.sdkInt})")
        appendLine()
        appendLine("== CPU ==")
        appendLine("Chipset   : ${s.cpuModel}")
        appendLine("Core      : ${s.cpuCores}")
        appendLine("Maks clock: ${s.cpuMaxMhz}")
        appendLine("GPU       : belum dibaca (akan di PHASE 4)")
        appendLine()
        appendLine("== RAM ==")
        appendLine("Terpakai  : ${s.ramTotalMb - s.ramAvailMb} / ${s.ramTotalMb} MB")
        appendLine("Low mem   : ${if (s.ramLowMemory) "YA" else "tidak"}")
        appendLine()
        appendLine("== BATERAI & THERMAL ==")
        appendLine("Baterai   : ${if (s.batteryLevel >= 0) "${s.batteryLevel}%" else "tidak tersedia"}")
        appendLine("Suhu      : ${s.batteryTempC?.let { String.format("%.1f C", it) } ?: "tidak tersedia"}")
        appendLine("Thermal   : ${s.thermalStatus}")
        appendLine()
        appendLine("== FRAME (PIXELFORGE sendiri) ==")
        if (f == null) {
            appendLine("Belum ada data")
        } else {
            appendLine("FPS       : ${String.format("%.1f", f.fps)}")
            appendLine("Frame time: ${String.format("%.2f", f.avgFrameMs)} ms")
            appendLine("Frame lambat: ${f.slowFrames} dari ${f.samples}")
        }
        appendLine()
        appendLine("FPS game lain tidak bisa dibaca aplikasi biasa.")
    }

    companion object {
        private const val REFRESH_MS = 1000L
    }
}
