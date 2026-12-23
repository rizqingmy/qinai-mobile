package com.qing.localai.system

import android.os.Process
import com.qing.localai.model.RamSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Galaxy Z Flip 5 (8GB RAM, One UI 7, Snapdragon 8 Gen 2, Rooted) system telemetry & root helpers.
 */
object DeviceMonitor {
    // SD 8 Gen 2 performance cores: 2x A710 (C3-C4) + 2x A715 (C5-C6) + 1x X3 Prime (C7)
    private const val SD8GEN2_PERF_CORE_MASK = "0xf8"

    fun readRamSnapshot(): RamSnapshot {
        return runCatching {
            var totalKb = 0L
            var availKb = 0L
            var swapTotalKb = 0L
            var swapFreeKb = 0L
            File("/proc/meminfo").forEachLine { line ->
                when {
                    line.startsWith("MemTotal:") -> totalKb = parseKb(line)
                    line.startsWith("MemAvailable:") -> availKb = parseKb(line)
                    line.startsWith("SwapTotal:") -> swapTotalKb = parseKb(line)
                    line.startsWith("SwapFree:") -> swapFreeKb = parseKb(line)
                }
            }
            RamSnapshot(
                availableMb = availKb / 1024L,
                totalMb = totalKb / 1024L,
                swapUsedMb = (swapTotalKb - swapFreeKb).coerceAtLeast(0L) / 1024L,
                swapTotalMb = swapTotalKb / 1024L,
            )
        }.getOrDefault(RamSnapshot(0, 0, 0, 0))
    }

    suspend fun checkRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        runSuCommand("id -u").getOrNull()?.trim() == "0"
    }

    /** Safely flushes clean kernel page caches without killing One UI 7 SystemUI. */
    suspend fun flushCleanCaches(): Result<String> = withContext(Dispatchers.IO) {
        runSuCommand("sync && echo 3 > /proc/sys/vm/drop_caches && echo ok")
    }

    /** Pins current Qing app process to Snapdragon 8 Gen 2 big/prime cores (3-7). */
    suspend fun pinToPerformanceCores(): Result<String> = withContext(Dispatchers.IO) {
        val pid = Process.myPid()
        runSuCommand("taskset -ap $SD8GEN2_PERF_CORE_MASK $pid")
    }

    /** Sets gentle oom_score_adj=100 so lmkd keeps Qing above cached apps while NEVER starving One UI 7. */
    suspend fun applyGentleOomScore(): Result<String> = withContext(Dispatchers.IO) {
        val pid = Process.myPid()
        runSuCommand("echo 100 > /proc/$pid/oom_score_adj && echo ok")
    }

    private fun runSuCommand(cmd: String): Result<String> {
        return runCatching {
            val proc = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            proc.outputStream.close()
            val out = proc.inputStream.bufferedReader().readText()
            val exit = proc.waitFor()
            if (exit == 0) out else error("su exit=$exit: $out")
        }
    }

    private fun parseKb(line: String): Long {
        return line.substringAfter(':').trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() ?: 0L
    }
}
