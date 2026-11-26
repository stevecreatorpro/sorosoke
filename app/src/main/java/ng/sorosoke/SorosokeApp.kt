package ng.sorosoke

import android.app.Application
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ng.sorosoke.notify.DailyReport
import ng.sorosoke.notify.Notifier
import ng.sorosoke.worker.AlertWorker
import java.util.concurrent.TimeUnit

class SorosokeApp : Application(), Configuration.Provider {

    // WorkManager starts on demand from this config (its auto-initializer is removed in the manifest).
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
        DailyReport.schedule(this)
        // Every 3 hours: warn about heavy rain/extreme heat tomorrow, and post the morning report if its alarm was missed.
        val request = PeriodicWorkRequestBuilder<AlertWorker>(3, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("weather_alerts", ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
