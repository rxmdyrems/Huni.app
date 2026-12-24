package com.metrolist.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportFormatterTest {
    private fun longNestedTrace(): String = buildString {
        appendLine("java.lang.IllegalStateException: outer failure while opening the player menu")
        repeat(300) { appendLine("\tat com.metrolist.music.ui.menu.PlayerMenuKt.frame$it(PlayerMenu.kt:${it + 1})") }
        for (cause in 1..6) {
            appendLine("Caused by: java.lang.RuntimeException: cause number $cause")
            repeat(200) { appendLine("\tat com.metrolist.music.deep.Cause${cause}Kt.frame$it(Cause$cause.kt:${it + 1})") }
        }
        appendLine("\tat android.os.Looper.loop(Looper.java:378)")
        appendLine("\tat android.app.ActivityThread.main(ActivityThread.java:10230)")
    }

    @Test
    fun longNestedTraceKeepsExceptionTopFramesAndAllCauses() {
        val trace = longNestedTrace()
        for (limit in listOf(1800, 900)) {
            val trimmed = CrashReportFormatter.trimTraceMiddle(trace, limit)
            assertTrue("Report must stay within limit $limit (was ${trimmed.length})", trimmed.length <= limit)
            assertTrue(
                "Report must start with the exception type and message",
                trimmed.startsWith("java.lang.IllegalStateException: outer failure while opening the player menu"),
            )
            assertTrue("Top frame must stay", trimmed.contains("PlayerMenuKt.frame0(PlayerMenu.kt:1)"))
            assertFalse("A partial method name must never start the report", trimmed.startsWith("ableLambdaImpl"))
            for (cause in 1..6) {
                assertTrue(
                    "Cause $cause header must stay",
                    trimmed.contains("Caused by: java.lang.RuntimeException: cause number $cause"),
                )
            }
            assertTrue("The middle must be marked as omitted", trimmed.contains("omitted from the middle"))
            assertTrue("The end of the trace must stay", trimmed.contains("ActivityThread.main"))
        }
    }

    @Test
    fun shortTraceIsNotChanged() {
        val trace = "java.lang.IllegalStateException: short\n\tat com.example.A.b(A.kt:1)\n\tat com.example.C.d(C.kt:2)"
        assertEquals(trace, CrashReportFormatter.trimTraceMiddle(trace, 1800))
    }

    @Test
    fun externalBodyKeepsHeaderAndExceptionWithinLimit() {
        val report = CrashReportFormatter.formatReport(
            metadata = listOf(
                "App version" to "0.9.27 (53)",
                "Android version" to "16 (SDK 36)",
                "Device model" to "Test Device",
                "Build flavor" to "foss",
                "Time" to "2026-12-22T13:00:00Z",
                "R8 map ID" to "aeac23b0bdd79e0108fdea1a62e98af259253dbab5ec8833d6e4c4f8085cf325",
            ),
            threadLabel = "main",
            trace = longNestedTrace(),
        )
        val body = CrashReportFormatter.externalBody(report, 1800)
        assertTrue(body.length <= 1800)
        assertTrue(body.contains("R8 map ID: aeac23b0bdd79e0108fdea1a62e98af259253dbab5ec8833d6e4c4f8085cf325"))
        assertTrue(body.contains("Thread: main"))
        assertTrue(body.contains("java.lang.IllegalStateException: outer failure while opening the player menu"))
        assertTrue(body.contains("Caused by: java.lang.RuntimeException: cause number 6"))
    }

    @Test
    fun extractsR8MapIdFromRuntimeTrace() {
        val id = CrashReportFormatter.r8MapId(
            "\tat com.example.Foo.bar(r8-map-id-aeac23b0bdd79e0108fdea1a62e98af259253dbab5ec8833d6e4c4f8085cf325:42)",
        )
        assertNotNull(id)
        assertEquals("aeac23b0bdd79e0108fdea1a62e98af259253dbab5ec8833d6e4c4f8085cf325", id)
        assertEquals(null, CrashReportFormatter.r8MapId("at com.example.Foo.bar(SourceFile:1)"))
    }
}
