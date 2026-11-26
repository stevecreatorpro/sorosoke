package ng.sorosoke.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ng.sorosoke.MainActivity
import ng.sorosoke.Phrases
import ng.sorosoke.R
import ng.sorosoke.data.Forecast

/** Builds and posts Sorosoke notifications in the language the user picked in the app. */
object Notifier {
    const val CHANNEL_ALERTS = "weather_alerts"
    const val CHANNEL_DAILY = "daily_report"

    fun createChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val l = localized(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, l.getString(R.string.alert_channel), NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DAILY, l.getString(R.string.daily_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    /** Resources in the app's chosen language (not just the phone's system language). */
    fun localized(ctx: Context): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return ctx
        val config = Configuration(ctx.resources.configuration)
        config.setLocale(locales[0])
        return ctx.createConfigurationContext(config)
    }

    fun canPost(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    /** True when the daily channel itself has been switched off (Samsung One UI does this to some apps). */
    fun dailyChannelBlocked(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        val ch = ctx.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL_DAILY) ?: return false
        return ch.importance == NotificationManager.IMPORTANCE_NONE
    }

    fun post(ctx: Context, channel: String, id: Int, title: String, text: String): Boolean {
        createChannels(ctx)
        if (!canPost(ctx)) return false
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_cap)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (channel == CHANNEL_ALERTS) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        return try {
            NotificationManagerCompat.from(ctx).notify(id, n); true
        } catch (e: SecurityException) {
            false
        }
    }

    /** "Today's weather for Lagos" + "Lagos now: Sky clear, 29°C. Rain is coming… High 31° · Low 24°". */
    fun postDaily(ctx: Context, f: Forecast): Boolean {
        val l = localized(ctx)
        val today = f.days.firstOrNull()
        val body = buildString {
            append(Phrases.spokenSummary(l, f))
            if (today != null) append("\n").append(l.getString(R.string.high_low, today.maxC, today.minC))
        }
        return post(ctx, CHANNEL_DAILY, ID_DAILY, l.getString(R.string.daily_title, f.place.name), body)
    }

    const val ID_DAILY = 7001
}
