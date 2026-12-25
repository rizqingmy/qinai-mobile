package com.qing.localai.system

import android.os.Process
import com.qing.localai.model.RamSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * System telemetry & Magisk/KernelSU/APatch root helpers for local LLM performance tuning.
 */
object DeviceMonitor {
    // Snapdragon 8 Gen 2 performance cores: 2x A710 (C3-C4) + 2x A715 (C5-C6) + 1x X3 Prime (C7)
    private const val SD8GEN2_PERF_CORE_MASK = "0xf8"

    private val SU_CANDIDATES = listOf(
        "su",
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/debug_ramdisk/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su",
        "/vendor/bin/su",
    )

    @Volatile
    private var cachedSuBinary: String? = null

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

    /** Probes standard su, Magisk, KernelSU, and APatch binaries and verifies uid=0. */
    suspend fun checkRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        val candidates = buildList {
            cachedSuBinary?.let { add(it) }
            addAll(SU_CANDIDATES)
        }.distinct()
        for (bin in candidates) {
            if (bin.startsWith("/") && !File(bin).exists()) continue
            val res = runSuBinary(bin, "id -u")
            val out = res.getOrNull()?.trim().orEmpty()
            if (out == "0" || out.lines().any { it.trim() == "0" }) {
                cachedSuBinary = bin
                return@withContext true
            }
        }
        false
    }

    /** Safely flushes clean kernel page caches without killing SystemUI. */
    suspend fun flushCleanCaches(): Result<String> = withContext(Dispatchers.IO) {
        runSuCommand("sync; echo 3 > /proc/sys/vm/drop_caches && echo ok")
    }

    /** Pins current QinAi process to high-performance cores (with fallback for 8-core SoCs). */
    suspend fun pinToPerformanceCores(): Result<String> = withContext(Dispatchers.IO) {
        val pid = Process.myPid()
        runSuCommand(
            "if command -v taskset >/dev/null 2>&1; then " +
                "(taskset -ap $SD8GEN2_PERF_CORE_MASK $pid || taskset -p $SD8GEN2_PERF_CORE_MASK $pid) && echo ok; " +
                "else renice -n -10 -p $pid && echo reniced; fi",
        )
    }

    /** Sets gentle oom_score_adj=100 so lmkd keeps QinAi above cached apps while never starving SystemUI. */
    suspend fun applyGentleOomScore(): Result<String> = withContext(Dispatchers.IO) {
        val pid = Process.myPid()
        runSuCommand("echo 100 > /proc/$pid/oom_score_adj && echo ok")
    }

    /**
     * Executes all enabled root tweaks in a single su session (one Magisk/KSU prompt)
     * and returns a human-readable summary of applied tweaks.
     */
    suspend fun applyRootTuningBatch(
        dropCaches: Boolean,
        pinPerfCores: Boolean,
        safeOomAdj: Boolean,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (!checkRootAvailable()) {
            return@withContext Result.failure(IllegalStateException("Root (su) denied or not detected"))
        }
        val pid = Process.myPid()
        val script = buildString {
            if (dropCaches) {
                append("sync; (echo 3 > /proc/sys/vm/drop_caches) && echo 'OK:CACHE' || echo 'FAIL:CACHE'; ")
            }
            if (pinPerfCores) {
                append(
                    "(taskset -ap $SD8GEN2_PERF_CORE_MASK $pid >/dev/null 2>&1 || " +
                        "taskset -p $SD8GEN2_PERF_CORE_MASK $pid >/dev/null 2>&1 || " +
                        "renice -n -10 -p $pid >/dev/null 2>&1) && echo 'OK:CPU' || echo 'FAIL:CPU'; ",
                )
            }
            if (safeOomAdj) {
                append("(echo 100 > /proc/$pid/oom_score_adj) && echo 'OK:OOM' || echo 'FAIL:OOM'; ")
            }
        }
        if (script.isBlank()) return@withContext Result.success(emptyList())

        runSuCommand(script).map { raw ->
            val lines = raw.lines().map { it.trim() }
            buildList {
                if ("OK:CACHE" in lines) add("Caches flushed")
                else if ("FAIL:CACHE" in lines) add("Cache flush blocked")
                if ("OK:CPU" in lines) add("Perf cores pinned")
                else if ("FAIL:CPU" in lines) add("CPU pin unsupported")
                if ("OK:OOM" in lines) add("oom_score_adj=100")
                else if ("FAIL:OOM" in lines) add("OOM adj blocked")
            }
        }
    }

    private fun runSuCommand(cmd: String): Result<String> {
        val bin = cachedSuBinary ?: "su"
        return runSuBinary(bin, cmd)
    }

    private fun runSuBinary(bin: String, cmd: String): Result<String> {
        return runCatching {
            val proc = ProcessBuilder(bin, "-c", cmd)
                .redirectErrorStream(true)
                .start()
            proc.outputStream.close()
            val out = proc.inputStream.bufferedReader().readText()
            val exit = proc.waitFor()
            if (exit == 0) out else error("$bin exit=$exit: ${out.trim().take(120)}")
        }
    }

    private fun parseKb(line: String): Long {
        return line.substringAfter(':').trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() ?: 0L
    }
}
