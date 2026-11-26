package ng.sorosoke

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import ng.sorosoke.notify.DailyReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DailyReportTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun reset() {
        ctx.getSharedPreferences("sorosoke", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun at(h: Int, m: Int, plusDays: Int = 0) = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, plusDays)
        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test fun nextTriggerIsTodayIfAheadElseTomorrow() {
        DailyReport.setTime(ctx, 7, 0)
        assertEquals(at(7, 0), DailyReport.nextTrigger(ctx, at(6, 0)))
        assertEquals(at(7, 0, plusDays = 1), DailyReport.nextTrigger(ctx, at(8, 30)))
    }

    @Test fun scheduleSetsAlarmAndDisableCancelsIt() {
        val shadow = shadowOf(ctx.getSystemService(AlarmManager::class.java))
        DailyReport.setEnabled(ctx, true)
        assertNotNull("alarm should be scheduled", shadow.peekNextScheduledAlarm())
        assertTrue(shadow.peekNextScheduledAlarm()!!.triggerAtTime > System.currentTimeMillis())
        DailyReport.setEnabled(ctx, false)
        assertNull("alarm should be cancelled", shadow.peekNextScheduledAlarm())
    }

    @Test fun sendPostsDailyNotificationFromSavedForecast() {
        // Save a forecast so the report works even without internet.
        val raw = javaClass.classLoader!!.getResource("kano.json").readText()
        ctx.getSharedPreferences("sorosoke", Context.MODE_PRIVATE).edit()
            .putString("place_name", "Kano").putString("place_region", "Kano State")
            .putFloat("place_lat", 12.0f).putFloat("place_lon", 8.5f)
            .putString("cache_json", raw).putLong("cache_time", 1L).putString("cache_place", "${12.0f.toDouble()},${8.5f.toDouble()}")
            .commit()
        shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val ok = runBlocking { DailyReport.send(ctx) }
        assertTrue("report should be posted", ok)
        val posted = shadowOf(ctx.getSystemService(NotificationManager::class.java)).allNotifications
        assertEquals(1, posted.size)
        val title = posted[0].extras.getString("android.title")
        assertTrue("title was: $title", title!!.startsWith("Today's weather for"))
        assertTrue(DailyReport.shownToday(ctx))
    }
}
