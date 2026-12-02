package com.khmarigou.weekdish.core.ui

import androidx.annotation.ArrayRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringArrayResource
import kotlin.random.Random

/**
 * One example from [examplesRes], picked at random each time the field appears (opening a screen, coming back
 * to a tab). Not saved on purpose: the tabs restore their saved state, which would show the same example again.
 */
@Composable
fun rememberRandomExample(@ArrayRes examplesRes: Int): String {
    val examples = stringArrayResource(examplesRes)
    val pick = remember(examplesRes) { Random.nextInt(0, Int.MAX_VALUE) }
    return examples.getOrElse(pick % examples.size.coerceAtLeast(1)) { "" }
}
