package ng.sorosoke.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ng.sorosoke.Phrases
import ng.sorosoke.R
import ng.sorosoke.data.WeatherRepository
import ng.sorosoke.notify.DailyReport
import ng.sorosoke.notify.Notifier

/** Background check that sends a weather warning in the user's chosen language. */
class AlertWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        // Backup for the morning report: if a battery saver killed the alarm, post it now.
        if (DailyReport.overdue(applicationContext)) DailyReport.send(applicationContext)
        DailyReport.schedule(applicationContext) // re-arm in case the alarm was lost

        val repo = WeatherRepository(applicationContext)
        val forecast = runCatching { repo.refresh() }.getOrElse { return Result.retry() }
        val tomorrow = forecast.days.getOrNull(1) ?: return Result.success()

        // Use the app's chosen language, not just the phone's system language.
        val ctx = Notifier.localized(applicationContext)
        val message = when {
            Phrases.isHeavyRain(tomorrow.code, tomorrow.rainMm) -> ctx.getString(R.string.alert_rain, forecast.place.name)
            tomorrow.maxC >= 38 -> ctx.getString(R.string.alert_heat, forecast.place.name, tomorrow.maxC)
            else -> return Result.success()
        }

        // Only warn once per day.
        val prefs = applicationContext.getSharedPreferences("sorosoke", Context.MODE_PRIVATE)
        val key = "alerted_${tomorrow.date}"
        if (prefs.getBoolean(key, false)) return Result.success()
        if (Notifier.post(applicationContext, Notifier.CHANNEL_ALERTS, tomorrow.date.hashCode(), ctx.getString(R.string.alert_title), message)) {
            prefs.edit().putBoolean(key, true).apply()
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = Notifier.CHANNEL_ALERTS
    }
}
