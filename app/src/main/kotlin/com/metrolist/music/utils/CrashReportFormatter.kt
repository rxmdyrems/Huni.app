package com.metrolist.music.utils

/**
 * Pure formatting helpers for crash reports. They do not depend on Android so they can be
 * unit-tested on the JVM. Local reports keep every frame; only shared reports are trimmed,
 * and then only from the middle while keeping every exception header.
 */
object CrashReportFormatter {
    const val MAX_GITHUB_BODY_CHARS = 1800
    const val MAX_GITHUB_URL_CHARS = 7500
    private const val MAX_MAIN_FRAMES = 8
    private const val MAX_CAUSE_FRAMES = 3
    private const val MAX_TAIL_LINES = 4

    fun formatReport(
        metadata: List<Pair<String, String>>,
        threadLabel: String,
        trace: String,
    ): String = buildString {
        appendLine("Huni crash report")
        appendLine("=================")
        metadata.forEach { (name, value) -> appendLine("$name: $value") }
        appendLine("Thread: $threadLabel")
        appendLine()
        appendLine("Stack trace:")
        appendLine("============")
        appendLine(trace.trim())
    }.trimEnd() + "\n"

    fun r8MapId(trace: String): String? =
        Regex("r8-map-id-([0-9a-fA-F]{16,})").find(trace)?.groupValues?.getOrNull(1)

    /**
     * Trim only the middle of a long stack trace. The main exception line, its top frames,
     * every "Caused by:" / "Suppressed:" header with leading frames, and the final frames stay.
     */
    fun trimTraceMiddle(trace: String, maxChars: Int): String {
        val clean = trace.trim()
        if (maxChars <= 0 || clean.length <= maxChars) return clean

        val lines = clean.lines()
        val firstContent = lines.indexOfFirst { it.isNotBlank() }
        if (firstContent < 0) return ""

        val mainHeader = lines[firstContent].trimEnd()
        val causeHeaderIndexes = lines.indices.filter { index ->
            val line = lines[index].trimStart()
            line.startsWith("Caused by:") || line.startsWith("Suppressed:")
        }

        fun build(mainFrames: Int, causeFrames: Int, tailLines: Int): String {
            val head = mutableListOf<String>()
            head += mainHeader

            val firstCause = causeHeaderIndexes.firstOrNull() ?: lines.size
            var taken = 0
            for (index in firstContent + 1 until firstCause) {
                val line = lines[index].trimEnd()
                if (line.isBlank()) continue
                if (taken >= mainFrames) break
                head += line
                taken++
            }

            causeHeaderIndexes.forEachIndexed { causePosition, headerIndex ->
                head += lines[headerIndex].trimEnd()
                val end = causeHeaderIndexes.getOrNull(causePosition + 1) ?: lines.size
                var causeTaken = 0
                for (index in headerIndex + 1 until end) {
                    val line = lines[index].trimEnd()
                    if (line.isBlank()) continue
                    if (causeTaken >= causeFrames) break
                    head += line
                    causeTaken++
                }
            }

            val tail = mutableListOf<String>()
            if (tailLines > 0) {
                for (index in lines.indices.reversed()) {
                    val line = lines[index].trimEnd()
                    if (line.isBlank()) continue
                    if (tail.size >= tailLines) break
                    if (line == mainHeader) continue
                    if (line !in tail) tail.add(0, line)
                }
            }

            val headText = head.joinToString("\n")
            val tailText = tail.joinToString("\n")
            val keptChars = headText.length + tailText.length
            val omitted = (clean.length - keptChars - 1).coerceAtLeast(0)
            val marker = "\n... [$omitted characters omitted from the middle] ...\n"
            return buildString {
                append(headText)
                append(marker)
                if (tailText.isNotEmpty()) append(tailText)
            }.trim()
        }

        val candidates = listOf(
            Triple(MAX_MAIN_FRAMES, MAX_CAUSE_FRAMES, MAX_TAIL_LINES),
            Triple(5, 2, 2),
            Triple(3, 1, 1),
            Triple(1, 0, 1),
            Triple(0, 0, 1),
            Triple(1, 1, 0),
            Triple(0, 0, 0),
        )
        for ((main, cause, tail) in candidates) {
            val candidate = build(main, cause, tail)
            if (candidate.length <= maxChars) return candidate
        }

        // Extreme cause chains: still keep both ends rather than cutting the exception line.
        val marker = "\n... [middle omitted] ...\n"
        val budget = (maxChars - marker.length).coerceAtLeast(2)
        val headBudget = (budget * 2) / 3
        val tailBudget = budget - headBudget
        return clean.take(headBudget) + marker + clean.takeLast(tailBudget)
    }

    fun externalBody(report: String, maxChars: Int = MAX_GITHUB_BODY_CHARS): String {
        val clean = report.trim()
        if (clean.length <= maxChars) return clean
        val headerEnd = clean.indexOf("Stack trace:")
        if (headerEnd < 0) return trimTraceMiddle(clean, maxChars)
        val header = clean.substring(0, headerEnd)
        val traceStart = clean.indexOf('\n', headerEnd).let { if (it < 0) clean.length else it + 1 }
        val trace = clean.substring(traceStart).trim()
        val headerWithPrefix = header + "Stack trace:\n============\n"
        val traceBudget = (maxChars - headerWithPrefix.length - 2).coerceAtLeast(200)
        return (headerWithPrefix + trimTraceMiddle(trace, traceBudget)).trim()
    }
}
