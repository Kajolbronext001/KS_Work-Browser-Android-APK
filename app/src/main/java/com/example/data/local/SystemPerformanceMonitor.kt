package com.example.data.local

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import android.view.Choreographer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class PerformanceMetrics(
    val liveFps: Int = 60,
    val appRamUsedMb: Long = 0L,
    val appRamMaxMb: Long = 256L,
    val deviceRamAvailMb: Long = 0L,
    val deviceRamTotalMb: Long = 0L,
    val appStorageMb: Float = 0f,
    val cacheStorageMb: Float = 0f,
    val deviceFreeStorageGb: Float = 0f
) {
    val deviceRamUsedPct: Int
        get() = if (deviceRamTotalMb > 0) {
            (((deviceRamTotalMb - deviceRamAvailMb).toFloat() / deviceRamTotalMb) * 100f).toInt().coerceIn(0, 100)
        } else 0

    val appRamPct: Int
        get() = if (appRamMaxMb > 0) {
            ((appRamUsedMb.toFloat() / appRamMaxMb) * 100f).toInt().coerceIn(0, 100)
        } else 0
}

/**
 * Real-time device RAM, internal phone storage, and Choreographer FPS telemetry monitor.
 * Powers the 100% local RAM + Phone Storage performance engine.
 */
class SystemPerformanceMonitor(private val context: Context) {

    private val _liveFps = MutableStateFlow(60)
    val liveFps: StateFlow<Int> = _liveFps.asStateFlow()

    private var frameCount = 0
    private var lastFrameTimestampNs = 0L
    private var isMonitoringFps = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isMonitoringFps) return
            if (lastFrameTimestampNs == 0L) {
                lastFrameTimestampNs = frameTimeNanos
            }
            frameCount++
            val elapsedNs = frameTimeNanos - lastFrameTimestampNs
            if (elapsedNs >= 500_000_000L) {
                val fps = ((frameCount * 1_000_000_000L) / elapsedNs).toInt().coerceIn(1, 144)
                _liveFps.value = fps
                frameCount = 0
                lastFrameTimestampNs = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun startFpsMonitor() {
        if (isMonitoringFps) return
        isMonitoringFps = true
        frameCount = 0
        lastFrameTimestampNs = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stopFpsMonitor() {
        isMonitoringFps = false
        runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
    }

    fun sampleMemoryAndStorage(): PerformanceMetrics {
        val runtime = Runtime.getRuntime()
        val usedHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
        val maxHeapMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)

        val actMgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actMgr?.getMemoryInfo(memInfo)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)

        val filesBytes = directorySize(context.filesDir) + directorySize(context.getDatabasePath("ks_work_pro_secure.db"))
        val cacheBytes = directorySize(context.cacheDir)

        val freeStorageGb = runCatching {
            val stat = StatFs(context.filesDir.path)
            (stat.availableBlocksLong * stat.blockSizeLong).toFloat() / (1024f * 1024f * 1024f)
        }.getOrDefault(0f)

        return PerformanceMetrics(
            liveFps = _liveFps.value,
            appRamUsedMb = usedHeapMb.coerceAtLeast(1L),
            appRamMaxMb = maxHeapMb,
            deviceRamAvailMb = availRamMb,
            deviceRamTotalMb = totalRamMb,
            appStorageMb = filesBytes / (1024f * 1024f),
            cacheStorageMb = cacheBytes / (1024f * 1024f),
            deviceFreeStorageGb = freeStorageGb
        )
    }

    fun trimCacheAndMemory(): Long {
        val freed = directorySize(context.cacheDir)
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                child.deleteRecursively()
            }
        }
        System.gc()
        return freed
    }

    private fun directorySize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }
}
