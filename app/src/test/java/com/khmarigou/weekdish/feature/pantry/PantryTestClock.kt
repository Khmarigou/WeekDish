package com.khmarigou.weekdish.feature.pantry

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Wednesday 2 December 2026: its week starts on Monday 30 November. */
val testClock: Clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
