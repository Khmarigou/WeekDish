package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable

/**
 * Scaffold content insets that also make room for the keyboard. The app is edge-to-edge, so the
 * window no longer shrinks when the keyboard opens: without this, fields at the bottom of a
 * scrolling screen stay hidden behind it.
 */
@Composable
fun keyboardAwareContentWindowInsets(): WindowInsets =
    ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime)
