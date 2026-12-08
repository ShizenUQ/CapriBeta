package com.caprichooms.capricore.ui.state

/**
 * Clean Kotlin adaptation of CapriCore's `apps/desktop/renderer/reply-pages.mjs`.
 * Splits assistant replies into readable sentence-bounded pages (up to 240 chars per page)
 * so floating dialogue stays crisp and paginated on mobile viewports.
 */
data class ReplyRecord(
    val id: String,
    val text: String,
)

data class ReplyPageView(
    val replyId: String,
    val text: String,
    val stateLabel: String,
    val index: Int,
    val total: Int,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
)

class ReplyPager(
    private val maxPageChars: Int = 220,
) {
    private val records = mutableListOf<ReplyRecord>()
    private var pages: List<PagedChunk> = emptyList()
    private var selectedIndex: Int = 0
    private var currentStateLabel: String = "LOCAL UI · STEP 1.1"

    private data class PagedChunk(
        val replyId: String,
        val text: String,
    )

    fun setInitialGreeting() {
        records.clear()
        records += ReplyRecord(
            id = "capri-welcome-1",
            text = "Signal link nominal. Main HUD shell is active on Android in Jetpack Compose. " +
                "API inference and voice synthesis arrive in Step 1.3; persona memory tuning arrives in Step 1.4.",
        )
        rebuild(selectLastReplyStart = true, stateLabel = "LOCAL UI · READY")
    }

    fun appendLocalPreviewTurn(userMessage: String) {
        val clean = userMessage.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return
        val nextId = "preview-${records.size + 1}"
        records += ReplyRecord(
            id = nextId,
            text = "Input queued locally: \"$clean\". " +
                "Step 1.1 verifies the paged reply bubble, dimming chrome, and safe-area composer layout. " +
                "Connect an OpenAI-compatible provider or local endpoint once Step 1.3 is enabled.",
        )
        if (records.size > 30) {
            records.removeAt(0)
        }
        rebuild(selectLastReplyStart = true, stateLabel = "PREVIEW · LOCAL ECHO")
    }

    fun step(direction: Int): ReplyPageView {
        if (pages.isEmpty()) return view()
        val delta = direction.coerceIn(-1, 1)
        selectedIndex = (selectedIndex + delta).coerceIn(0, pages.lastIndex)
        return view()
    }

    fun view(): ReplyPageView {
        if (pages.isEmpty()) {
            return ReplyPageView(
                replyId = "",
                text = "",
                stateLabel = currentStateLabel,
                index = 0,
                total = 0,
                hasPrevious = false,
                hasNext = false,
            )
        }
        val safeIndex = selectedIndex.coerceIn(0, pages.lastIndex)
        val chunk = pages[safeIndex]
        return ReplyPageView(
            replyId = chunk.replyId,
            text = chunk.text,
            stateLabel = currentStateLabel,
            index = safeIndex,
            total = pages.size,
            hasPrevious = safeIndex > 0,
            hasNext = safeIndex < pages.lastIndex,
        )
    }

    private fun rebuild(selectLastReplyStart: Boolean, stateLabel: String) {
        currentStateLabel = stateLabel
        val oldCount = pages.size
        pages = records.flatMap { record ->
            splitIntoPages(record.text, maxPageChars).map { chunk ->
                PagedChunk(replyId = record.id, text = chunk)
            }
        }
        selectedIndex = if (selectLastReplyStart && pages.isNotEmpty()) {
            val latestId = records.last().id
            val firstOfLatest = pages.indexOfFirst { it.replyId == latestId }
            if (firstOfLatest >= 0) firstOfLatest else pages.lastIndex
        } else {
            selectedIndex.coerceIn(0, maxOf(0, oldCount - 1))
        }
    }

    private fun splitIntoPages(raw: String, maxChars: Int): List<String> {
        val normalized = raw.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) return emptyList()
        if (normalized.length <= maxChars) return listOf(normalized)

        val sentences = normalized.split(Regex("(?<=[.!?])\\s+"))
        val result = mutableListOf<String>()
        val current = StringBuilder()

        for (sentence in sentences) {
            if (sentence.length > maxChars) {
                if (current.isNotEmpty()) {
                    result += current.toString()
                    current.clear()
                }
                var start = 0
                while (start < sentence.length) {
                    val hardEnd = minOf(start + maxChars, sentence.length)
                    val end = if (hardEnd < sentence.length) {
                        val lastSpace = sentence.lastIndexOf(' ', hardEnd)
                        if (lastSpace > start) lastSpace else hardEnd
                    } else {
                        hardEnd
                    }
                    result += sentence.substring(start, end).trim()
                    start = end
                    while (start < sentence.length && sentence[start] == ' ') start++
                }
                continue
            }

            if (current.isEmpty()) {
                current.append(sentence)
            } else if (current.length + 1 + sentence.length <= maxChars) {
                current.append(' ').append(sentence)
            } else {
                result += current.toString()
                current.clear()
                current.append(sentence)
            }
        }

        if (current.isNotEmpty()) {
            result += current.toString()
        }
        return result
    }
}
