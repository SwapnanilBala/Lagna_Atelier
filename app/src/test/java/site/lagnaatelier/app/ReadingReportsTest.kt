package site.lagnaatelier.app

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.lagnaatelier.app.account.FakeSite
import site.lagnaatelier.app.data.LagnaApi
import site.lagnaatelier.app.data.ReadingReports
import site.lagnaatelier.app.data.ReportReason
import site.lagnaatelier.app.data.ReportSurface

class ReadingReportsTest {
    @Test
    fun sendsTheWordsTheReasonAndTheNoteSignedOut() = FakeSite().use { site ->
        site.on("POST /api/reading-report", 201, """{"received":true}""")
        runBlocking {
            ReadingReports(LagnaApi(site.baseUrl), "android/1.0 (1)")
                .send(ReportSurface.PalmReading, ReportReason.Harmful, " The words. ", " Unkind ", "de")
        }
        val call = site.callsTo("POST /api/reading-report").single()
        assertEquals(null, call.authorization)
        val body = JSONObject(call.body)
        assertEquals("palm-reading", body.getString("surface"))
        assertEquals("harmful", body.getString("reason"))
        assertEquals("The words.", body.getString("excerpt"))
        assertEquals("Unkind", body.getString("note"))
        assertEquals("android/1.0 (1)", body.getString("client"))
        assertEquals("de", body.getString("language"))
    }

    @Test
    fun anEmptyNoteIsLeftOut() {
        val body = JSONObject(ReadingReports.body(ReportSurface.LifeArea, ReportReason.Other, "x", "  ", "c", "en"))
        assertFalse(body.has("note"))
    }

    @Test
    fun staysWithinTheSitesLimitsAndNeverSplitsACharacter() {
        assertEquals("ab", ReadingReports.clip("ab\uD83D\uDE00", 3))
        val chapters = (1..9).map { "Chapter $it " + "word ".repeat(600) }
        val joined = ReadingReports.join(chapters)
        assertTrue(joined.length <= ReadingReports.MAX_READING)
        (1..9).forEach { assertTrue("Chapter $it" in joined) }
        assertEquals("a\n\nb", ReadingReports.join(listOf("a", " ", "b")))
    }
}
