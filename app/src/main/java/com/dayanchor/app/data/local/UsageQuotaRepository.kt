package com.dayanchor.app.data.local

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import java.time.LocalDate
import java.time.ZoneId

/**
 * B06: Reads local-day per-package foreground usage in minutes using UsageStatsManager.
 * Returns an empty map safely when Usage Access permission is not granted.
 */
class UsageQuotaRepository(private val context: Context) {

    fun isUsageAccessGranted(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTodayUsageMinutesByPackage(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Map<String, Int> {
        if (!isUsageAccessGranted()) return emptyMap()
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()

        val startOfDayMs = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startOfDayMs,
            nowMs,
        ) ?: return emptyMap()

        val result = HashMap<String, Int>()
        for (item in stats) {
            val totalMin = (item.totalTimeInForeground / 60_000L).toInt()
            if (totalMin > 0) {
                val prev = result[item.packageName] ?: 0
                result[item.packageName] = maxOf(prev, totalMin)
            }
        }
        return result
    }
}

