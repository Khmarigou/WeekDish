package com.khmarigou.weekdish.data.update

import com.khmarigou.weekdish.data.preferences.InMemoryPreferencesDataStore
import com.khmarigou.weekdish.domain.update.AvailableUpdate
import com.khmarigou.weekdish.domain.update.UpdateState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class GitHubUpdateRepositoryTest {

    private class MutableClock(var now: Instant) : Clock() {
        override fun instant(): Instant = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }

    private val clock = MutableClock(Instant.parse("2026-12-05T10:00:00Z"))
    private val dataStore = InMemoryPreferencesDataStore()
    private var requests = 0
    private var answer: (Request) -> Response = { response(it, 200, release("v1.3.0")) }

    private val client = mockk<OkHttpClient> {
        every { newCall(any()) } answers {
            val request = firstArg<Request>()
            requests++
            mockk<Call> { every { execute() } answers { answer(request) } }
        }
    }

    private fun repository(installed: String = "1.2.1") =
        GitHubUpdateRepository(client, dataStore, clock, installed, Dispatchers.Unconfined)

    private fun response(request: Request, code: Int, body: String = "") = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("status $code")
        .body(body.toResponseBody())
        .build()

    private fun release(tag: String, apk: Boolean = true) = """
        {
          "tag_name": "$tag",
          "html_url": "https://github.com/Khmarigou/WeekDish/releases/tag/$tag",
          "draft": false,
          "prerelease": false,
          "body": "Notes",
          "assets": [
            ${if (apk) """{"name": "WeekDish-1.3.0.apk", "browser_download_url": "https://example.org/WeekDish-1.3.0.apk"}""" else ""}
          ]
        }
    """.trimIndent()

    private val expected = AvailableUpdate(
        version = "1.3.0",
        releasePageUrl = "https://github.com/Khmarigou/WeekDish/releases/tag/v1.3.0",
        downloadUrl = "https://example.org/WeekDish-1.3.0.apk"
    )

    @Test
    fun `a newer release is shown until the user opens it`() = runTest {
        val repository = repository()
        repository.checkIfDue()

        assertEquals(UpdateState.Available(expected, seen = false), repository.observeState().first())
        repository.markSeen("1.3.0")
        assertEquals(UpdateState.Available(expected, seen = true), repository.observeState().first())
    }

    @Test
    fun `the release is asked once a day`() = runTest {
        val repository = repository()
        repository.checkIfDue()
        clock.now = clock.now.plus(Duration.ofHours(23))
        repository.checkIfDue()
        assertEquals(1, requests)

        clock.now = clock.now.plus(Duration.ofHours(1))
        repository.checkIfDue()
        assertEquals(2, requests)
    }

    @Test
    fun `a network failure is retried at the next launch`() = runTest {
        answer = { throw IOException("offline") }
        val repository = repository()
        repository.checkIfDue()
        answer = { response(it, 200, release("v1.3.0")) }
        repository.checkIfDue()

        assertEquals(2, requests)
        assertEquals(UpdateState.Available(expected, seen = false), repository.observeState().first())
    }

    @Test
    fun `the installed version or an older one shows nothing`() = runTest {
        repository(installed = "1.3.0").checkIfDue()
        assertEquals(UpdateState.None, repository(installed = "1.3.0").observeState().first())
    }

    @Test
    fun `turned off, nothing is asked nor shown`() = runTest {
        val repository = repository()
        repository.checkIfDue()
        repository.setCheckEnabled(false)
        clock.now = clock.now.plus(Duration.ofDays(2))
        repository.checkIfDue()

        assertEquals(1, requests)
        assertFalse(repository.observeCheckEnabled().first())
        assertEquals(UpdateState.None, repository.observeState().first())
    }

    @Test
    fun `no release yet keeps showing nothing`() = runTest {
        answer = { response(it, 404, """{"message": "Not Found"}""") }
        val repository = repository()
        repository.checkIfDue()
        assertEquals(UpdateState.None, repository.observeState().first())
    }

    @Test
    fun `release parsing`() {
        assertEquals(expected, GitHubReleaseParser.parse(release("v1.3.0")))
        assertNull(GitHubReleaseParser.parse(release("v1.3.0", apk = false))?.downloadUrl)
        assertNull(GitHubReleaseParser.parse(release("v1.3.0").replace("\"prerelease\": false", "\"prerelease\": true")))
        assertNull(GitHubReleaseParser.parse("<html>rate limited</html>"))
    }
}
