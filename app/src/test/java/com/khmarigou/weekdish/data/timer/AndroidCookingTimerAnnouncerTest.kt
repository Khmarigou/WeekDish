package com.khmarigou.weekdish.data.timer

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioAttributes
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Duration
import java.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class AndroidCookingTimerAnnouncerTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = requireNotNull(context.getSystemService<NotificationManager>())
    private val alarms = shadowOf(requireNotNull(context.getSystemService<AlarmManager>()))
    private val announcer = AndroidCookingTimerAnnouncer(context)
    private val end = Instant.now().plusSeconds(600)

    private fun timer(state: CookingTimerState) =
        CookingTimer(3, CookingTimerRequest(7L, "Crêpes", 1, Duration.ofMinutes(90)), state)

    private fun posted(): Notification = manager.activeNotifications.single().notification
    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    private fun Notification.actionTitles() = actions.map { it.title.toString() }

    @Before
    fun allowEverything() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun `a running timer counts down silently and sets an exact alarm`() {
        announcer.announce(timer(CookingTimerState.Running(end)))

        val notification = posted()
        assertEquals(AndroidCookingTimerAnnouncer.CHANNEL_RUNNING, notification.channelId)
        assertTrue(notification.text(), Regex("Fin à \\d+:\\d{2}.* · Étape 2 · 1 h 30 min").matches(notification.text()))
        assertEquals(end.toEpochMilli(), notification.`when`)
        // Several timers must not be folded together: their countdowns would be hidden.
        assertTrue(NotificationCompat.isRequestPromotedOngoing(notification))
        assertEquals("cooking_timer3", notification.group)
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(listOf("Pause", "+1 min", "Arrêter"), notification.actionTitles())
        assertEquals(end.toEpochMilli(), alarms.scheduledAlarms.single().triggerAtMs)
        assertNotNull(alarms.scheduledAlarms.single().alarmClockInfo)
        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            manager.getNotificationChannel(AndroidCookingTimerAnnouncer.CHANNEL_RUNNING).importance
        )
    }

    @Test
    fun `a paused timer has no alarm`() {
        announcer.announce(timer(CookingTimerState.Running(end)))
        announcer.announce(timer(CookingTimerState.Paused(Duration.ofSeconds(65))))

        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertEquals("En pause, reste 1:05 · Étape 2 · 1 h 30 min", posted().text())
        assertEquals(listOf("Reprendre", "+1 min", "Arrêter"), posted().actionTitles())
    }

    @Test
    fun `the end repeats an alarm sound, then stays silently`() {
        announcer.announce(timer(CookingTimerState.Ringing(end)))
        assertTrue(posted().flags and Notification.FLAG_INSISTENT != 0)
        val channel = manager.getNotificationChannel(posted().channelId)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertEquals(AudioAttributes.USAGE_ALARM, channel.audioAttributes.usage)

        announcer.announce(timer(CookingTimerState.Finished(end)))
        assertFalse(posted().flags and Notification.FLAG_INSISTENT != 0)
        assertEquals(AndroidCookingTimerAnnouncer.CHANNEL_RUNNING, posted().channelId)
        assertEquals("Terminé ! Étape 2 · 1 h 30 min", posted().text())
    }

    @Test
    fun `a stopped timer leaves nothing behind`() {
        announcer.announce(timer(CookingTimerState.Running(end)))
        announcer.forget(3)

        assertTrue(manager.activeNotifications.isEmpty())
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test
    fun `a tap opens the step of the timer, once`() {
        val running = timer(CookingTimerState.Running(end))
        announcer.announce(running)

        val intent = shadowOf(posted().contentIntent).savedIntent
        assertEquals(CookingStepLink(recipeId = 7L, stepIndex = 1), CookingStepLink.from(intent))

        intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(CookingStepLink.from(intent))
        assertNull(CookingStepLink.from(Intent(Intent.ACTION_MAIN)))
    }

    @Test
    fun `without exact alarms the timer is still scheduled`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertFalse(announcer.canRingOnTime())

        announcer.announce(timer(CookingTimerState.Running(end)))

        assertEquals(end.toEpochMilli(), alarms.scheduledAlarms.single().triggerAtMs)
    }
}
