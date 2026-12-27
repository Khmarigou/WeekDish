package com.khmarigou.weekdish.data.timer

import android.content.Context
import android.content.Intent
import com.khmarigou.weekdish.MainActivity
import com.khmarigou.weekdish.domain.timer.CookingTimer

/** Step of a recipe to show, carried by the notification of its timer. */
data class CookingStepLink(val recipeId: Long, val stepIndex: Int) {

    companion object {
        private const val ACTION = "com.khmarigou.weekdish.timer.OPEN_STEP"
        private const val EXTRA_RECIPE_ID = "recipe_id"
        private const val EXTRA_STEP_INDEX = "step_index"

        /** Comes back to the window already open, if any, instead of adding one. */
        fun intentFor(context: Context, timer: CookingTimer): Intent = Intent(context, MainActivity::class.java)
            .setAction(ACTION)
            .putExtra(EXTRA_RECIPE_ID, timer.request.recipeId)
            .putExtra(EXTRA_STEP_INDEX, timer.request.stepIndex)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )

        fun from(intent: Intent?): CookingStepLink? {
            if (intent?.action != ACTION) return null
            // Reopened from the recent apps: the notification was dealt with long ago.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            val recipeId = intent.getLongExtra(EXTRA_RECIPE_ID, 0L).takeIf { it > 0 } ?: return null
            return CookingStepLink(recipeId, intent.getIntExtra(EXTRA_STEP_INDEX, 0))
        }
    }
}
