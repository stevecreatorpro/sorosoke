package ng.sorosoke.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ng.sorosoke.MainActivity
import ng.sorosoke.Phrases
import ng.sorosoke.R
import ng.sorosoke.data.WeatherRepository

/** Background check that sends a weather warning in the user's chosen language. */
class AlertWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val repo = WeatherRepository(applicationContext)
        val forecast = runCatching { repo.refresh() }.getOrElse { return Result.retry() }
        val tomorrow = forecast.days.getOrNull(1) ?: return Result.success()

        // Use the app's chosen language, not just the phone's system language.
        val ctx = localizedContext()
        val message = when {
            Phrases.isHeavyRain(tomorrow.code, tomorrow.rainMm) -> ctx.getString(R.string.alert_rain, forecast.place.name)
            tomorrow.maxC >= 38 -> ctx.getString(R.string.alert_heat, forecast.place.name, tomorrow.maxC)
            else -> return Result.success()
        }

        // Only warn once per day.
        val prefs = applicationContext.getSharedPreferences("sorosoke", Context.MODE_PRIVATE)
        val key = "alerted_${tomorrow.date}"
        if (prefs.getBoolean(key, false)) return Result.success()

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val open = PendingIntent.getActivity(
            applicationContext, 0, Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_cap)
            .setContentTitle(ctx.getString(R.string.alert_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(tomorrow.date.hashCode(), notification)
        prefs.edit().putBoolean(key, true).apply()
        return Result.success()
    }

    private fun localizedContext(): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return applicationContext
        val config = android.content.res.Configuration(applicationContext.resources.configuration)
        config.setLocale(locales[0])
        return applicationContext.createConfigurationContext(config)
    }

    companion object {
        const val CHANNEL_ID = "weather_alerts"
    }
}
