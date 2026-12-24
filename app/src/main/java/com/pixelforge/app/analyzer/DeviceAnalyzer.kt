package com.pixelforge.app.analyzer

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import java.io.File

data class DeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val cpuModel: String,
    val cpuCores: Int,
    val cpuMaxMhz: String,
    val ramTotalMb: Long,
    val ramAvailMb: Long,
    val ramLowMemory: Boolean,
    val batteryLevel: Int,
    val batteryTempC: Double?,
    val thermalStatus: String
)

object DeviceAnalyzer {

    fun snapshot(context: Context): DeviceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)

        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val tempTenths = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempC = if (tempTenths == Int.MIN_VALUE) null else tempTenths / 10.0

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager

        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            cpuModel = readCpuModel(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuMaxMhz = readCpuMaxMhz(),
            ramTotalMb = mi.totalMem / (1024 * 1024),
            ramAvailMb = mi.availMem / (1024 * 1024),
            ramLowMemory = mi.lowMemory,
            batteryLevel = pct,
            batteryTempC = tempC,
            thermalStatus = thermalName(pm.currentThermalStatus)
        )
    }

    private fun readCpuModel(): String {
        val fromFile = try {
            File("/proc/cpuinfo").useLines { lines ->
                lines.firstOrNull { it.startsWith("Hardware") || it.startsWith("model name") }
                    ?.substringAfter(":")?.trim()?.takeIf { it.isNotEmpty() }
            }
        } catch (e: Exception) {
            null
        }
        return fromFile ?: Build.HARDWARE.takeIf { it.isNotBlank() } ?: "tidak tersedia"
    }

    private fun readCpuMaxMhz(): String {
        return try {
            val khz = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq").readText().trim().toLong()
            "${khz / 1000} MHz"
        } catch (e: Exception) {
            "tidak tersedia"
        }
    }

    private fun thermalName(status: Int): String = when (status) {
        PowerManager.THERMAL_STATUS_NONE -> "Normal"
        PowerManager.THERMAL_STATUS_LIGHT -> "Ringan"
        PowerManager.THERMAL_STATUS_MODERATE -> "Sedang"
        PowerManager.THERMAL_STATUS_SEVERE -> "Berat"
        PowerManager.THERMAL_STATUS_CRITICAL -> "Kritis"
        PowerManager.THERMAL_STATUS_EMERGENCY -> "Darurat"
        PowerManager.THERMAL_STATUS_SHUTDOWN -> "Mati otomatis"
        else -> "Tidak diketahui"
    }
}
