package ng.sorosoke

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ng.sorosoke.worker.AlertWorker
import java.util.concurrent.TimeUnit

class SorosokeApp : Application(), Configuration.Provider {

    // WorkManager starts on demand from this config (its auto-initializer is removed in the manifest).
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                AlertWorker.CHANNEL_ID, getString(R.string.alert_channel), NotificationManager.IMPORTANCE_HIGH
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        // Check tomorrow's forecast every 6 hours and warn about heavy rain or extreme heat.
        val request = PeriodicWorkRequestBuilder<AlertWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("weather_alerts", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
