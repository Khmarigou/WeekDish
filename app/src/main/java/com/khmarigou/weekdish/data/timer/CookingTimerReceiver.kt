package com.khmarigou.weekdish.data.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Alarms and notification buttons of the timers, and the system events (restart, app update, exact alarms
 * allowed) after which alarms have to be set again. Works with the app closed.
 */
class CookingTimerReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: CookingTimerRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val id = intent.getIntExtra(EXTRA_TIMER_ID, 0)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (action) {
                    ACTION_DUE -> repository.refresh()
                    ACTION_PAUSE -> repository.pause(id)
                    ACTION_RESUME -> repository.resume(id)
                    ACTION_EXTEND -> repository.extend(id)
                    ACTION_STOP -> repository.stop(id)
                    else -> repository.restore()
                }
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        const val EXTRA_TIMER_ID = "timer_id"
        const val ACTION_DUE = "com.khmarigou.weekdish.timer.DUE"
        const val ACTION_PAUSE = "com.khmarigou.weekdish.timer.PAUSE"
        const val ACTION_RESUME = "com.khmarigou.weekdish.timer.RESUME"
        const val ACTION_EXTEND = "com.khmarigou.weekdish.timer.EXTEND"
        const val ACTION_STOP = "com.khmarigou.weekdish.timer.STOP"
    }
}
