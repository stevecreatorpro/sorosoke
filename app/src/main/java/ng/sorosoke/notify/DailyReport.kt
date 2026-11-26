package ng.sorosoke.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ng.sorosoke.data.WeatherRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * The morning weather report.
 *
 * When the phone allows exact alarms (Android 13 and older, or Android 14+ once the user allows
 * "Alarms & reminders") it uses setExactAndAllowWhileIdle, which fires on time even in Doze.
 * Otherwise it uses setWindow with a 15-minute window. A plain inexact alarm was NOT used:
 * Android may deliver those up to 75% of the remaining time late (a 7:00 report could arrive
 * in the evening). Alarms are cleared by a reboot, so
 * [Rescheduler] sets it again after boot, app updates and clock changes. The 6-hourly
 * AlertWorker also posts the report later in the day if this alarm was killed by a battery saver.
 */
object DailyReport {
    private const val PREFS = "sorosoke"

    fun enabled(ctx: Context) = prefs(ctx).getBoolean("daily_enabled", true)
    fun hour(ctx: Context) = prefs(ctx).getInt("daily_hour", 7)
    fun minute(ctx: Context) = prefs(ctx).getInt("daily_minute", 0)

    fun setEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("daily_enabled", on).apply()
        schedule(ctx)
    }

    fun setTime(ctx: Context, hour: Int, minute: Int) {
        prefs(ctx).edit().putInt("daily_hour", hour).putInt("daily_minute", minute).apply()
        schedule(ctx)
    }

    /** Next time the report is due (today if still ahead, otherwise tomorrow). */
    fun nextTrigger(ctx: Context, now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour(ctx)); set(Calendar.MINUTE, minute(ctx))
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= now) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, 0, Intent(ctx, Receiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.cancel(pi)
        if (!enabled(ctx)) return
        val at = nextTrigger(ctx)
        val exact = canExact(ctx)
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setWindow(AlarmManager.RTC_WAKEUP, at, 15 * 60_000L, pi)
        } catch (e: SecurityException) {
            am.setWindow(AlarmManager.RTC_WAKEUP, at, 15 * 60_000L, pi)
        }
        Log.i("Sorosoke", "Daily report scheduled for ${Date(at)} (exact=$exact)")
    }

    /** Exact alarms: always allowed before Android 12; on 12+ only with "Alarms & reminders" access. */
    fun canExact(ctx: Context): Boolean =
        android.os.Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun todayKey() = "daily_shown_" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun shownToday(ctx: Context) = prefs(ctx).getBoolean(todayKey(), false)

    /** True when it is past today's report time and nothing was shown yet (alarm missed). */
    fun overdue(ctx: Context): Boolean {
        if (!enabled(ctx) || shownToday(ctx)) return false
        val c = Calendar.getInstance()
        val mins = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return mins >= hour(ctx) * 60 + minute(ctx) && c.get(Calendar.HOUR_OF_DAY) < 21
    }

    /** Fetches the forecast (falls back to the saved one) and posts the notification. */
    suspend fun send(ctx: Context): Boolean {
        val repo = WeatherRepository(ctx)
        val forecast = withTimeoutOrNull(8_000) { runCatching { repo.refresh() }.getOrNull() } ?: repo.cached()
            ?: return false
        val ok = Notifier.postDaily(ctx, forecast)
        if (ok) prefs(ctx).edit().putBoolean(todayKey(), true).apply()
        return ok
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Fired by the alarm: post the report, then book tomorrow's. */
    class Receiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val app = context.applicationContext
            val pending = goAsync() // up to ~10 s to finish
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (!shownToday(app)) send(app)
                } finally {
                    schedule(app)
                    pending.finish()
                }
            }
        }
    }

    /** Alarms are wiped by reboots, app updates and clock changes: set it again. */
    class Rescheduler : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            schedule(context.applicationContext)
        }
    }
}
