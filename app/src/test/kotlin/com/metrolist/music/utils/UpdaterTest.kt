package com.metrolist.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    private fun asset(name: String, arch: String, variant: String) =
        ReleaseAsset(name, "https://example.invalid/$name", 10_000_000L, arch, variant)

    @Test
    fun parsesVersionCodeFromKotlinGradleConfig() {
        val buildFile = """
            android {
                defaultConfig {
                    versionCode = 53
                    versionName = "0.9.27"
                }
            }
        """.trimIndent()

        assertTrue(Updater.isUpdateAvailable(52, Updater.parseVersionCode(buildFile)))
        assertFalse(Updater.isUpdateAvailable(53, Updater.parseVersionCode(buildFile)))
    }

    @Test
    fun rejectsBuildFileWithoutVersionCode() {
        try {
            Updater.parseVersionCode("versionName = \"0.9.27\"")
            throw AssertionError("Expected a missing versionCode to fail")
        } catch (_: IllegalStateException) {
            // Expected: failing closed prevents a release-name-only comparison.
        }
    }

    @Test
    fun comparesVersionCodesNotVersionNames() {
        assertTrue(Updater.isUpdateAvailable(52, 53))
        assertFalse(Updater.isUpdateAvailable(53, 53))
        assertFalse(Updater.isUpdateAvailable(54, 53))
        assertFalse(Updater.isUpdateAvailable(53, 52))
    }

    @Test
    fun selectsAssetForInstalledFlavorAndAbi() {
        val assets = listOf(
            asset("Huni.apk", "universal", "foss"),
            asset("Huni-arm64-v8a.apk", "arm64-v8a", "foss"),
            asset("Huni-x86_64.apk", "x86_64", "foss"),
            asset("Huni-with-Google-Cast.apk", "universal", "gms"),
            asset("Huni-izzy.apk", "universal", "izzy"),
        )

        assertEquals(
            "Huni-arm64-v8a.apk",
            Updater.selectAsset(assets, "foss", listOf("arm64-v8a", "armeabi-v7a"))?.name,
        )
        assertEquals(
            "Huni-arm64-v8a.apk",
            Updater.selectAsset(assets, "foss", listOf("arm64-v8a"))?.name,
        )
        assertEquals(
            "Huni-x86_64.apk",
            Updater.selectAsset(assets, "foss", listOf("x86_64"))?.name,
        )
        // A device ABI with no dedicated APK falls back to the universal foss APK.
        assertEquals(
            "Huni.apk",
            Updater.selectAsset(
                assets.filterNot { it.name == "Huni-arm64-v8a.apk" },
                "foss",
                listOf("armeabi-v7a", "arm64-v8a"),
            )?.name,
        )
        assertEquals(
            "Huni-with-Google-Cast.apk",
            Updater.selectAsset(assets, "gms", listOf("arm64-v8a"))?.name,
        )
    }

    @Test
    fun neverSelectsAssetForIzzyAndHandlesMissingAssets() {
        val assets = listOf(
            asset("Huni.apk", "universal", "foss"),
            asset("Huni-izzy.apk", "universal", "izzy"),
        )
        assertNull(Updater.selectAsset(assets, "izzy", listOf("arm64-v8a")))
        assertNull(Updater.selectAsset(assets.filterNot { it.variant == "foss" }, "foss", listOf("arm64-v8a")))
        assertNull(Updater.selectAsset(emptyList(), "foss", listOf("arm64-v8a")))
    }

    @Test
    fun matchesShortAbiNamesAndRejectsWrongAbi() {
        val assets = listOf(
            asset("Huni-arm64.apk", "arm64", "foss"),
            asset("Huni-x86.apk", "x86", "foss"),
        )
        assertEquals("Huni-arm64.apk", Updater.selectAsset(assets, "foss", listOf("arm64-v8a"))?.name)
        assertNull(Updater.selectAsset(assets, "foss", listOf("x86_64")))
    }
}
