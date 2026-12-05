package com.khmarigou.weekdish.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class UpdateCheckPolicyTest {

    private val now = Instant.parse("2026-12-05T10:00:00Z")
    private val update = AvailableUpdate(version = "1.3.0", releasePageUrl = "https://example.org/1.3.0")

    @Test
    fun `a check happens at most once a day`() {
        assertTrue(UpdateCheckPolicy.isCheckDue(lastCheck = null, now = now))
        assertFalse(UpdateCheckPolicy.isCheckDue(now.minusSeconds(3_600), now))
        assertTrue(UpdateCheckPolicy.isCheckDue(now.minusSeconds(24 * 3_600), now))
        // Clock set back: the stored date is in the future and must not block checks for days.
        assertTrue(UpdateCheckPolicy.isCheckDue(now.plusSeconds(3_600), now))
    }

    @Test
    fun `only a newer version is available, seen once the user opened it`() {
        assertEquals(UpdateState.None, UpdateCheckPolicy.stateFor("1.2.1", latest = null, seenVersion = null))
        assertEquals(UpdateState.None, UpdateCheckPolicy.stateFor("1.3.0", update, seenVersion = null))
        assertEquals(UpdateState.None, UpdateCheckPolicy.stateFor("1.4.0-debug", update, seenVersion = null))
        assertEquals(
            UpdateState.Available(update, seen = false),
            UpdateCheckPolicy.stateFor("1.2.1-debug", update, seenVersion = "1.2.5")
        )
        assertEquals(
            UpdateState.Available(update, seen = true),
            UpdateCheckPolicy.stateFor("1.2.1", update, seenVersion = "1.3.0")
        )
    }
}
