package app.tarkeez

import android.app.AppOpsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/** Daily rules persist across process restarts. Usage is measured by Android, not a UI timer. */
object DailyLimits {
    private const val PREF = "daily_limits_v1"
    private const val RULES = "rules"
    private const val LOCKS = "locks"
    private const val WARNED = "warned"
    private const val CHANNEL = "daily_limits"
    private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun json(c: Context, key: String): JSONObject = try {
        JSONObject(prefs(c).getString(key, "{}") ?: "{}")
    } catch (_: Exception) { JSONObject() }
    private fun save(c: Context, key: String, value: JSONObject) {
        prefs(c).edit().putString(key, value.toString()).apply()
    }
    fun hasAccess(c: Context): Boolean {
        val ops = c.getSystemService(AppOpsManager::class.java)
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) ==
            AppOpsManager.MODE_ALLOWED
    }
    fun rules(c: Context): Map<String, Int> {
        val obj = json(c, RULES)
        return obj.keys().asSequence().associateWith { obj.optInt(it) }.filterValues { it > 0 }
    }
    private fun day() = LocalDate.now().toEpochDay()
    fun locked(c: Context, pkg: String): Boolean = json(c, LOCKS).optLong(pkg, -1L) == day()
    /** Never allow a rule already locked today to be removed or weakened. */
    fun set(c: Context, pkg: String, minutes: Int): Boolean {
        if (rules(c).containsKey(pkg)) check(c, pkg)
        if (locked(c, pkg)) return false
        val obj = json(c, RULES)
        if (minutes <= 0) obj.remove(pkg) else obj.put(pkg, minutes.coerceIn(1, 1440))
        save(c, RULES, obj)
        return true
    }
    /** Reconstruct foreground intervals from system events, including screen-off transitions. */
    fun usage(c: Context): Map<String, Long> {
        if (!hasAccess(c)) return emptyMap()
        val now = System.currentTimeMillis()
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val events = c.getSystemService(UsageStatsManager::class.java).queryEvents(start, now)
        val e = UsageEvents.Event()
        val totals = mutableMapOf<String, Long>()
        var active: String? = null
        var since = start
        fun close(at: Long) {
            val p = active ?: return
            totals[p] = (totals[p] ?: 0L) + (at - since).coerceAtLeast(0L)
            active = null
        }
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                1 -> { close(e.timeStamp); active = e.packageName; since = e.timeStamp }
                2 -> if (active == e.packageName) close(e.timeStamp)
                16 -> close(e.timeStamp) // screen non-interactive
            }
        }
        close(now)
        return totals
    }
    fun check(c: Context, pkg: String): String? {
        val limits = rules(c)
        val limit = limits[pkg] ?: return null
        if (locked(c, pkg)) return "daily_limit"
        if (!hasAccess(c)) return null
        val used = usage(c)[pkg] ?: 0L
        val target = limit * 60_000L
        if (used >= target) {
            val locks = json(c, LOCKS)
            locks.put(pkg, day())
            save(c, LOCKS, locks)
            return "daily_limit"
        }
        if (used >= (target - 600_000L).coerceAtLeast(0L) && used > 0L) {
            val warned = json(c, WARNED)
            if (warned.optLong(pkg, -1L) != day()) {
                warned.put(pkg, day())
                save(c, WARNED, warned)
                warn(c, pkg, ((target - used + 59_999L) / 60_000L).toInt())
            }
        }
        return null
    }
    private fun warn(c: Context, pkg: String, remaining: Int) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Daily limits / الحدود اليومية", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val name = try { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString() } catch (_: Exception) { pkg }
        val en = c.resources.configuration.locales[0].language == "en"
        val msg = if (en) "$name: $remaining min left before today's block" else "$name: متبقي $remaining دقيقة قبل الحظر اليومي"
        try {
            nm.notify(pkg.hashCode(), NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_tarkeez).setContentTitle(if (en) "Daily limit" else "الحد اليومي")
                .setContentText(msg).setContentIntent(open).setAutoCancel(true).build())
        } catch (_: SecurityException) { }
    }
}
