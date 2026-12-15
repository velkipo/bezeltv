package dev.velkipo.bezeltv.data.system

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.util.Locale

/**
 * Lightweight 0-permission snapshot of device RAM and internal storage usage.
 * Designed to be polled only while the user is actively viewing Home and the pill is enabled.
 */
data class SystemStatsSnapshot(
    val ramText: String,
    val ramProgress: Float,
    val diskText: String,
    val diskProgress: Float
)

object SystemStatsReader {

    private const val BYTES_PER_GB = 1_073_741_824.0

    fun readSnapshot(context: Context): SystemStatsSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val ramPair = runCatching {
            am?.getMemoryInfo(memInfo)
            val total = memInfo.totalMem.coerceAtLeast(1L)
            val used = (total - memInfo.availMem).coerceIn(0L, total)
            used to total
        }.getOrDefault(0L to 0L)

        val diskPair = runCatching {
            val stats = StatFs(Environment.getDataDirectory().path)
            val total = stats.totalBytes.coerceAtLeast(1L)
            val used = (total - stats.availableBytes).coerceIn(0L, total)
            used to total
        }.getOrDefault(0L to 0L)

        return SystemStatsSnapshot(
            ramText = formatGbPair(ramPair.first, ramPair.second),
            ramProgress = computeRatio(ramPair.first, ramPair.second),
            diskText = formatGbPair(diskPair.first, diskPair.second),
            diskProgress = computeRatio(diskPair.first, diskPair.second)
        )
    }

    internal fun formatGbPair(usedBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0L) return "0/0G"
        val usedGb = usedBytes / BYTES_PER_GB
        val totalGb = totalBytes / BYTES_PER_GB
        return String.format(Locale.US, "%.1f/%.1fG", usedGb, totalGb)
    }

    internal fun computeRatio(usedBytes: Long, totalBytes: Long): Float {
        if (totalBytes <= 0L) return 0f
        return (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}
