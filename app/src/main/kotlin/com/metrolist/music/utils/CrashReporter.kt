package com.metrolist.music.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.metrolist.music.BuildConfig
import com.metrolist.music.constants.CrashReportingEnabledKey
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Prepares redacted crash reports locally. The app never posts crash data itself. */
object CrashReporter {
    private const val LEGACY_FILE_NAME = "pending_crash_report.txt"
    private const val PENDING_FILE_NAME = "pending.txt"
    private const val REPORT_DIR = "crash_reports"
    private const val SHARE_FILE_NAME = "Huni-crash-report.txt"

    fun init(context: Context) = Unit

    // Non-fatal and watchdog paths remain local-only; fatal reports are shown next launch.
    fun reportNonFatal(throwable: Throwable) = Unit
    fun reportAnr(mainThreadStack: Array<StackTraceElement>, blockedMs: Long) = Unit

    fun saveFatal(context: Context, thread: Thread, throwable: Throwable) {
        runCatching {
            if (!isEnabled(context)) return
            val report = buildReport(context, thread.name, thread.id, formatThrowable(throwable))
            val dir = reportDir(context).apply { mkdirs() }
            val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")
                .withZone(ZoneId.systemDefault())
                .format(Instant.now())
            // Keep the full report in an archive, and copy it to the pending slot for next launch.
            dir.resolve("Huni-crash-$stamp.txt").writeText(report)
            dir.resolve(PENDING_FILE_NAME).writeText(report)
        }
    }

    fun isEnabled(context: Context): Boolean = runCatching {
        context.dataStore.get(CrashReportingEnabledKey, defaultValue = true)
    }.getOrDefault(true)

    fun readPending(context: Context): String? = runCatching {
        val pending = reportDir(context).resolve(PENDING_FILE_NAME).takeIf { it.exists() && it.length() > 0 }
        val legacy = context.filesDir.resolve(LEGACY_FILE_NAME).takeIf { it.exists() && it.length() > 0 }
        (pending ?: legacy)?.readText()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    /** Removes only the pending marker. Archived full reports stay in filesDir/crash_reports. */
    fun deletePending(context: Context) = runCatching {
        reportDir(context).resolve(PENDING_FILE_NAME).delete()
        context.filesDir.resolve(LEGACY_FILE_NAME).delete()
    }

    fun latestArchivedReport(context: Context): File? = runCatching {
        reportDir(context).listFiles()
            ?.filter { it.isFile && it.name.startsWith("Huni-crash-") && it.name.endsWith(".txt") }
            ?.maxByOrNull { it.lastModified() }
    }.getOrNull()

    fun fakeReport(): String = formatPreviewReport(
        metadata = listOf(
            "Time" to "2026-12-22T12:00:00Z",
            "App version" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            "Android version" to "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            "Device model" to sanitize("${Build.MANUFACTURER} ${Build.MODEL}"),
            "Build flavor" to BuildConfig.FLAVOR,
            "R8 map ID" to "preview (not a real crash)",
        ),
        threadLabel = "main (id=2)",
        trace = """
            java.lang.IllegalStateException: Preview crash report
            	at com.remycamiguel.huni.Preview.example(Preview.kt:1)
            	at androidx.compose.runtime.internal.ComposableLambdaImpl.invoke(ComposableLambda.kt:131)
            Caused by: java.io.IOException: Preview cause
            	at com.remycamiguel.huni.Preview.cause(Preview.kt:10)
            	... 2 more
        """.trimIndent(),
    )

    internal fun formatPreviewReport(
        metadata: List<Pair<String, String>>,
        threadLabel: String,
        trace: String,
    ): String = CrashReportFormatter.formatReport(metadata, threadLabel, sanitize(trace))

    private fun buildReport(
        context: Context,
        threadName: String,
        threadId: Long,
        trace: String,
    ): String {
        val cleanTrace = sanitize(trace)
        val metadata = listOf(
            "Time" to DateTimeFormatter.ISO_OFFSET_DATE_TIME
                .withZone(ZoneId.systemDefault())
                .format(Instant.now()),
            "App version" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            "Android version" to "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            "Device model" to sanitize("${Build.MANUFACTURER} ${Build.MODEL}"),
            "Build flavor" to BuildConfig.FLAVOR,
            "R8 map ID" to (CrashReportFormatter.r8MapId(cleanTrace) ?: "not available (debug build)"),
        )
        return formatPreviewReport(metadata, "$threadName (id=$threadId)", cleanTrace)
    }

    private fun formatThrowable(throwable: Throwable): String =
        StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()

    private fun reportDir(context: Context) = File(context.filesDir, REPORT_DIR)

    fun githubUri(report: String): Uri {
        val title = "Crash: Huni ${BuildConfig.VERSION_NAME}"
        var body = CrashReportFormatter.externalBody(report)
        var uri = githubUriFor(title, body)
        // GitHub rejects very long URLs. Shrink the body from the middle until the link fits.
        var limit = body.length
        while (uri.toString().length > CrashReportFormatter.MAX_GITHUB_URL_CHARS && limit > 240) {
            limit = (limit * 3) / 4
            body = CrashReportFormatter.externalBody(report, limit)
            uri = githubUriFor(title, body)
        }
        return uri
    }

    private fun githubUriFor(title: String, body: String): Uri =
        Uri.parse("https://github.com/rxmdyrems/Huni.app/issues/new").buildUpon()
            .appendQueryParameter("title", title)
            .appendQueryParameter("body", body)
            .build()

    fun emailUri(report: String): Uri =
        Uri.parse("mailto:camiguel.remy@gmail.com").buildUpon()
            .appendQueryParameter("subject", "Huni crash report ${BuildConfig.VERSION_NAME}")
            .appendQueryParameter("body", CrashReportFormatter.externalBody(report))
            .build()

    /** Shares the full saved report as a text file through the app FileProvider. */
    fun shareFile(context: Context, report: String): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, REPORT_DIR).apply { mkdirs() }
        val file = dir.resolve(SHARE_FILE_NAME).apply { writeText(report) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Huni crash report ${BuildConfig.VERSION_NAME}")
            clipData = ClipData.newRawUri("Huni crash report", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share crash report"))
    }

    internal fun sanitize(input: String): String {
        var result = input
        result = Regex("/storage(?:/[^\\s\\\"')\\]}]*)?", RegexOption.IGNORE_CASE).replace(result, "<storage>")
        result = Regex("/data/user(?:/[^\\s\\\"')\\]}]*)?", RegexOption.IGNORE_CASE).replace(result, "<data>")
        result = Regex("/data/data(?:/[^\\s\\\"')\\]}]*)?", RegexOption.IGNORE_CASE).replace(result, "<data>")
        result = Regex("https?://[^\\s\\\"')\\]]+").replace(result) { it.value.substringBefore('?').substringBefore('#') }
        result = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}").replace(result, "<email>")
        return result
    }
}
