package com.khmarigou.weekdish.core.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import android.app.PendingIntent
import androidx.core.app.PendingIntentCompat
import androidx.core.content.ContextCompat

/**
 * Opens the system share sheet and calls [onTargetChosen] only once the user picks an app in it:
 * closing the sheet without choosing calls nothing. Returns the function that opens the sheet for
 * a send intent and a title.
 */
@Composable
fun rememberShareChooser(onTargetChosen: () -> Unit): (send: Intent, title: String) -> Unit {
    val context = LocalContext.current
    val currentOnTargetChosen by rememberUpdatedState(onTargetChosen)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                currentOnTargetChosen()
            }
        }
        // The share sheet answers through a pending intent of this app: no other app has to reach it.
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(targetChosenAction(context)),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return remember(context) {
        { send, title ->
            val callback = Intent(targetChosenAction(context)).setPackage(context.packageName)
            // Mutable: the share sheet adds the chosen app to the intent before sending it.
            val chosen = PendingIntentCompat.getBroadcast(
                context,
                TARGET_CHOSEN_REQUEST_CODE,
                callback,
                PendingIntent.FLAG_UPDATE_CURRENT,
                true
            )
            val chooser = if (chosen != null) {
                Intent.createChooser(send, title, chosen.intentSender)
            } else {
                Intent.createChooser(send, title)
            }
            context.startActivity(chooser)
        }
    }
}

private fun targetChosenAction(context: Context) = "${context.packageName}.SHARE_TARGET_CHOSEN"

private const val TARGET_CHOSEN_REQUEST_CODE = 41
