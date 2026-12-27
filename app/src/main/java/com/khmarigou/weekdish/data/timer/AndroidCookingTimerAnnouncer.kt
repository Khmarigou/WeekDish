package com.khmarigou.weekdish.data.timer

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import com.khmarigou.weekdish.MainActivity
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.ui.formatCountdown
import com.khmarigou.weekdish.core.ui.formatTimerLength
import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRules
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import java.util.Date
import java.util.Locale

/**
 * Alarms and notifications of the phone itself: nothing runs in the background meanwhile, the countdown
 * shown in the notification is animated by the system.
 */
class AndroidCookingTimerAnnouncer(private val context: Context) : CookingTimerAnnouncer {

    private val notifications = NotificationManagerCompat.from(context)
    private val alarms = context.getSystemService<AlarmManager>()

    override fun canRingOnTime(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms?.canScheduleExactAlarms() == true

    override fun announce(timer: CookingTimer) {
        schedule(timer)
        val texts = localizedContext()
        createChannels(texts)
        val notification = notificationOf(timer, texts)
        // A new notification starts, or stops, the sound for sure. Otherwise it is updated in place, to stay unfolded.
        val shown = notifications.activeNotifications.firstOrNull { it.tag == TAG && it.id == timer.id }?.notification
        if (shown != null && shown.channelId != notification.channelId) notifications.cancel(TAG, timer.id)
        // Without the permission there is no notification; the timer still shows in the app.
        if (notifications.areNotificationsEnabled()) {
            @SuppressLint("MissingPermission")
            notifications.notify(TAG, timer.id, notification)
        }
    }

    // canRingOnTime() is the permission check.
    @SuppressLint("MissingPermission")
    override fun schedule(timer: CookingTimer) {
        val alarmManager = alarms ?: return
        val due = actionIntent(CookingTimerReceiver.ACTION_DUE, timer.id)
        val at = CookingTimerRules.nextChange(timer.state)?.toEpochMilli()
        when {
            at == null -> alarmManager.cancel(due)
            !canRingOnTime() -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, due)
            // The only kind of alarm the system never delays while the phone sleeps.
            timer.state is CookingTimerState.Running ->
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, openIntent(timer)), due)
            else -> alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, due)
        }
    }

    override fun forget(id: Int) {
        alarms?.cancel(actionIntent(CookingTimerReceiver.ACTION_DUE, id))
        notifications.cancel(TAG, id)
    }

    private fun notificationOf(timer: CookingTimer, texts: Context): Notification {
        val state = timer.state
        val step = texts.getString(
            R.string.timer_notification_step,
            timer.request.stepIndex + 1,
            formatTimerLength(texts.resources, timer.request.duration.seconds)
        )
        val builder = NotificationCompat.Builder(
            context,
            if (state is CookingTimerState.Ringing) CHANNEL_RINGING else CHANNEL_RUNNING
        )
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(timer.request.recipeTitle)
            .setContentIntent(openIntent(timer))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            // On its own rather than folded with the other timers, which would hide the countdowns.
            .setGroup("$TAG${timer.id}")
        when (state) {
            is CookingTimerState.Running -> builder
                // The end time can still be read when the system folds several timers together.
                .setContentText(
                    texts.getString(
                        R.string.timer_notification_ends,
                        DateFormat.getTimeFormat(texts).format(Date.from(state.endsAt)),
                        step
                    )
                )
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setOngoing(true)
                // Android 16+: never grouped, and the time left also shows in the status bar.
                .setRequestPromotedOngoing(true)
                .setShowWhen(true)
                .setWhen(state.endsAt.toEpochMilli())
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(0, texts.getString(R.string.timer_pause), actionIntent(CookingTimerReceiver.ACTION_PAUSE, timer.id))
            is CookingTimerState.Paused -> builder
                .setContentText(
                    texts.getString(R.string.timer_notification_paused, formatCountdown(remainingSeconds(state)), step)
                )
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setOngoing(true)
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(formatCountdown(remainingSeconds(state)))
                .addAction(0, texts.getString(R.string.timer_resume), actionIntent(CookingTimerReceiver.ACTION_RESUME, timer.id))
            is CookingTimerState.Ringing -> builder
                .setContentText(texts.getString(R.string.timer_notification_finished, step))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDeleteIntent(actionIntent(CookingTimerReceiver.ACTION_STOP, timer.id))
            is CookingTimerState.Finished -> builder
                .setContentText(texts.getString(R.string.timer_notification_finished, step))
                .setDeleteIntent(actionIntent(CookingTimerReceiver.ACTION_STOP, timer.id))
        }
        return builder
            .addAction(0, texts.getString(R.string.timer_extend), actionIntent(CookingTimerReceiver.ACTION_EXTEND, timer.id))
            .addAction(0, texts.getString(R.string.timer_stop), actionIntent(CookingTimerReceiver.ACTION_STOP, timer.id))
            .build()
            .apply {
                // Repeats the sound until the timer is stopped or CookingTimerRules.RINGING_TIME is over.
                if (state is CookingTimerState.Ringing) flags = flags or Notification.FLAG_INSISTENT
            }
    }

    private fun remainingSeconds(state: CookingTimerState.Paused): Long = (state.remaining.toMillis() + 999) / 1000

    private fun createChannels(texts: Context) {
        val running = NotificationChannelCompat.Builder(CHANNEL_RUNNING, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(texts.getString(R.string.timer_channel_running))
            .setShowBadge(false)
            .build()
        val ringing = NotificationChannelCompat.Builder(CHANNEL_RINGING, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName(texts.getString(R.string.timer_channel_ringing))
            // Alarm volume: heard even when the phone is on silent.
            .setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setVibrationEnabled(true)
            .setVibrationPattern(longArrayOf(0, 600, 400, 600, 400))
            .build()
        notifications.createNotificationChannelsCompat(listOf(running, ringing))
    }

    // Only matters to app bundles split by language: the app is published as an APK holding every language.
    @SuppressLint("AppBundleLocaleChanges")
    private fun localizedContext(): Context {
        // Before Android 13 the application context keeps the device language, whatever the app language is.
        val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.getDefault()) }
        return context.createConfigurationContext(configuration)
    }

    private fun actionIntent(action: String, id: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        id,
        Intent(context, CookingTimerReceiver::class.java)
            .setAction(action)
            .putExtra(CookingTimerReceiver.EXTRA_TIMER_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun openIntent(timer: CookingTimer): PendingIntent = PendingIntent.getActivity(
        context,
        timer.id,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        const val CHANNEL_RUNNING = "cooking_timers_running"
        const val CHANNEL_RINGING = "cooking_timers_ringing"
        const val TAG = "cooking_timer"
    }
}
