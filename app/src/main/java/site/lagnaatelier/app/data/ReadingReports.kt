package site.lagnaatelier.app.data

import org.json.JSONObject

/** The generated readings that can be reported, under the names POST /api/reading-report takes. */
enum class ReportSurface(val id: String) {
    LifeArea("life-area"),
    AskClassics("ask-classics"),
    YogaClassics("yoga-classics"),
    VargaNote("varga-note"),
    CurrentPeriod("current-period"),
    PeriodReading("period-reading"),
    LifeChapter("life-chapter"),
    PalmReading("palm-reading"),
    PalmAnswer("palm-answer"),
    PdfReport("pdf-report"),
}

enum class ReportReason(val id: String) {
    Offensive("offensive"),
    Harmful("harmful"),
    Wrong("wrong"),
    Other("other"),
}

/*
 * "Report this reading": sends the reading's words, the reason and the
 * reader's note to the site, signed in or not. The words go along because the
 * site keeps no copy of what it wrote. No birth details and no name are added.
 */
class ReadingReports(private val api: LagnaApi, private val client: String) {

    suspend fun send(surface: ReportSurface, reason: ReportReason, reading: String, note: String, language: String) {
        api.postJson(PATH, body(surface, reason, reading, note, client, language))
    }

    companion object {
        const val PATH = "/api/reading-report"
        const val MAX_READING = 6000
        const val MAX_NOTE = 1000

        fun body(
            surface: ReportSurface,
            reason: ReportReason,
            reading: String,
            note: String,
            client: String,
            language: String,
        ): String = JSONObject().apply {
            put("surface", surface.id)
            put("reason", reason.id)
            put("excerpt", clip(reading.trim(), MAX_READING))
            clip(note.trim(), MAX_NOTE).takeIf { it.isNotEmpty() }?.let { put("note", it) }
            put("client", client.take(40))
            put("language", language.take(10))
        }.toString()

        /** The first [max] characters, never ending on half of a surrogate pair. */
        internal fun clip(text: String, max: Int): String {
            if (text.length <= max) return text
            val cut = text.take(max)
            return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
        }

        /**
         * Several passages as one text within the limit. When they do not all
         * fit, each keeps an equal share from its start, so a long report still
         * shows every chapter and not just the first few.
         */
        fun join(passages: List<String>): String {
            val texts = passages.map { it.trim() }.filter { it.isNotEmpty() }
            if (texts.isEmpty()) return ""
            val whole = texts.joinToString("\n\n")
            if (whole.length <= MAX_READING) return whole
            val share = MAX_READING / texts.size - 3
            return texts.joinToString("\n\n") { clip(it, share) }
        }
    }
}
