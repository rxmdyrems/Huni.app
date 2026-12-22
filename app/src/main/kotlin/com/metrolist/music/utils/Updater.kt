/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import android.content.Context
import android.os.Build
import com.metrolist.music.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val description: String,
    val releaseDate: String,
    val assets: List<ReleaseAsset>,
    val versionCode: Int? = null,
)

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long,
    val architecture: String,
    val variant: String, // "foss", "gms" or "izzy"
)

enum class UpdateErrorKind {
    OFFLINE,
    RATE_LIMITED,
    SERVER,
    NO_ASSET,
    STORAGE,
    DOWNLOAD,
    CHECKSUM,
    INVALID_APK,
    SIGNATURE,
    VERSION,
    PERMISSION,
    INSTALL,
    DISABLED,
}

class UpdateException(
    val kind: UpdateErrorKind,
    message: String,
    val retryAfterSeconds: Long? = null,
) : Exception(message)

fun UpdateErrorKind.userMessage(): String = when (this) {
    UpdateErrorKind.OFFLINE -> "No internet connection. Connect and try again."
    UpdateErrorKind.RATE_LIMITED -> "GitHub is temporarily limiting update checks. Try again later."
    UpdateErrorKind.SERVER -> "The update server did not answer correctly. Try again later."
    UpdateErrorKind.NO_ASSET -> "This release has no APK for this build and device."
    UpdateErrorKind.STORAGE -> "Not enough free storage to download the update."
    UpdateErrorKind.DOWNLOAD -> "The download failed. Check your connection and retry."
    UpdateErrorKind.CHECKSUM -> "The update checksum did not match. The file was removed."
    UpdateErrorKind.INVALID_APK -> "The downloaded file is not a valid Huni update."
    UpdateErrorKind.SIGNATURE -> "This update is signed with a different key. Uninstall Huni once, then install it again. On-device data will be cleared."
    UpdateErrorKind.VERSION -> "This update does not have a higher version code than the installed app."
    UpdateErrorKind.PERMISSION -> "Android blocked the install. Allow Huni to install unknown apps, then try again."
    UpdateErrorKind.INSTALL -> "Android could not install the update. Try again."
    UpdateErrorKind.DISABLED -> "This build gets updates from its app store."
}

object Updater {
    private const val CHECK_INTERVAL_MILLIS = 24 * 60 * 60 * 1000L
    private const val GITHUB_API_BASE = "https://api.github.com/repos/rxmdyrems/Huni.app"
    private const val RAW_BASE = "https://raw.githubusercontent.com/rxmdyrems/Huni.app"
    private const val PREFS_NAME = "huni_updater"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_CACHED_RELEASE = "cached_release"

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    var lastCheckTime = -1L
        private set

    @Volatile
    private var cachedReleaseInfo: ReleaseInfo? = null
    @Volatile
    private var cachedAllReleases: List<ReleaseInfo> = emptyList()
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        lastCheckTime = prefs.getLong(KEY_LAST_CHECK, -1L)
        cachedReleaseInfo = prefs.getString(KEY_CACHED_RELEASE, null)?.let { raw ->
            runCatching { parseRelease(JSONObject(raw), includeVersionCode = true) }.getOrNull()
        }
    }

    /** Izzy builds are updated by the store; never self-update there. */
    fun isSelfUpdateAvailable(): Boolean =
        BuildConfig.UPDATER_AVAILABLE && BuildConfig.FLAVOR != "izzy"

    /** The release API has no versionCode field, so read it from the tagged app build file. */
    private suspend fun getVersionCodeForTag(tagName: String): Int {
        require(tagName.matches(Regex("v[0-9A-Za-z][0-9A-Za-z._-]{0,63}"))) { "Invalid release tag." }
        val buildFile = getText("$RAW_BASE/$tagName/app/build.gradle.kts")
        return parseVersionCode(buildFile)
    }

    internal fun parseVersionCode(buildFile: String): Int =
        Regex("(?m)^[ \\t]*versionCode[ \\t]*=[ \\t]*(\\d+)[ \\t]*$")
            .find(buildFile)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull()
            ?: error("Could not find versionCode in the tagged app build file.")

    fun isUpdateAvailable(currentVersionCode: Int, latestVersionCode: Int): Boolean =
        latestVersionCode > currentVersionCode

    internal fun versionCode(archive: android.content.pm.PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) archive.longVersionCode
        else @Suppress("DEPRECATION") archive.versionCode.toLong()

    internal fun selectAsset(
        assets: List<ReleaseAsset>,
        flavor: String,
        supportedAbis: List<String>,
    ): ReleaseAsset? {
        if (flavor == "izzy") return null
        val forFlavor = assets.filter { it.variant == flavor }
        if (forFlavor.isEmpty()) return null

        // Prefer an APK built for the device's first supported ABI, then fall back to universal.
        for (abi in supportedAbis) {
            val match = forFlavor.firstOrNull { asset ->
                asset.architecture != "universal" && assetMatchesAbi(asset.architecture, abi)
            }
            if (match != null) return match
        }
        return forFlavor.firstOrNull { it.architecture == "universal" }
    }

    private fun assetMatchesAbi(assetArch: String, abi: String): Boolean {
        val arch = assetArch.lowercase()
        val device = abi.lowercase()
        if (arch == device) return true
        return when (device) {
            "arm64-v8a" -> arch in setOf("arm64", "arm64-v8a", "aarch64")
            "armeabi-v7a" -> arch in setOf("arm", "armeabi", "armeabi-v7a", "armv7")
            "x86_64" -> arch in setOf("x64", "x86_64", "amd64")
            "x86" -> arch == "x86"
            else -> false
        }
    }

    fun selectAssetForCurrentDevice(release: ReleaseInfo): ReleaseAsset? =
        if (!isSelfUpdateAvailable()) null
        else selectAsset(release.assets, BuildConfig.FLAVOR, Build.SUPPORTED_ABIS.toList())

    private fun parseRelease(json: JSONObject, includeVersionCode: Boolean): ReleaseInfo {
        val tagName = json.getString("tag_name")
        val cleanVersion = tagName.removePrefix("v")
        return ReleaseInfo(
            tagName = tagName,
            versionName = cleanVersion,
            description = json.optString("body").takeIf { it.isNotBlank() && it != "null" }
                ?: ReleaseNotes.fallbackDescription(cleanVersion),
            releaseDate = json.optString("published_at"),
            assets = parseAssets(json.optJSONArray("assets") ?: JSONArray()),
            versionCode = if (includeVersionCode) json.optInt("version_code", 0).takeIf { it > 0 } else null,
        )
    }

    /** Parse release assets from GitHub API response. */
    internal fun parseAssets(assetsArray: JSONArray): List<ReleaseAsset> {
        val assets = mutableListOf<ReleaseAsset>()
        for (i in 0 until assetsArray.length()) {
            val asset = assetsArray.getJSONObject(i)
            val name = asset.getString("name")
            if (!name.endsWith(".apk")) continue
            val downloadUrl = asset.getString("browser_download_url")
            val size = asset.getLong("size")
            val (arch, variant) = when {
                name == "Huni-with-Google-Cast.apk" -> "universal" to "gms"
                name == "Huni-izzy.apk" -> "universal" to "izzy"
                name == "Huni.apk" -> "universal" to "foss"
                name.startsWith("app-") && name.endsWith("-release.apk") -> {
                    name.removePrefix("app-").removeSuffix("-release.apk") to "foss"
                }
                name.startsWith("app-") && name.endsWith("-with-Google-Cast.apk") -> {
                    name.removePrefix("app-").removeSuffix("-with-Google-Cast.apk") to "gms"
                }
                name.startsWith("Huni-") && name.endsWith(".apk") -> {
                    val middle = name.removePrefix("Huni-").removeSuffix(".apk")
                    if (middle in setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")) {
                        middle to "foss"
                    } else {
                        "universal" to "foss"
                    }
                }
                else -> null to null
            }
            if (arch != null && variant != null) {
                assets.add(ReleaseAsset(name, downloadUrl, size, arch, variant))
            }
        }
        return assets
    }

    private fun githubRequest(url: String): Request =
        Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Huni/${BuildConfig.VERSION_NAME} (Android)")
            .build()

    private fun getText(url: String): String {
        val response = try {
            http.newCall(githubRequest(url)).execute()
        } catch (e: IOException) {
            throw UpdateException(UpdateErrorKind.OFFLINE, "No internet connection", null)
        }
        response.use { res ->
            if (res.code == 403 || res.code == 429) {
                val remaining = res.header("X-RateLimit-Remaining")
                if (res.code == 429 || remaining == "0") {
                    val reset = res.header("X-RateLimit-Reset")?.toLongOrNull()
                    val retryAfter = reset?.let { (it - System.currentTimeMillis() / 1000L).coerceAtLeast(0L) }
                    throw UpdateException(
                        UpdateErrorKind.RATE_LIMITED,
                        "GitHub rate limit reached",
                        retryAfter,
                    )
                }
                throw UpdateException(UpdateErrorKind.SERVER, "GitHub returned ${res.code}")
            }
            if (!res.isSuccessful) {
                throw UpdateException(UpdateErrorKind.SERVER, "GitHub returned ${res.code}")
            }
            return res.body?.string() ?: throw UpdateException(UpdateErrorKind.SERVER, "Empty response")
        }
    }

    /** Fetch latest stable release from GitHub API. */
    suspend fun getLatestRelease(forceRefresh: Boolean = false): Result<ReleaseInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!forceRefresh && cachedReleaseInfo != null) return@runCatching cachedReleaseInfo!!
                val json = JSONObject(getText("$GITHUB_API_BASE/releases/latest"))
                if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                    throw UpdateException(UpdateErrorKind.SERVER, "Latest GitHub release is not stable")
                }
                val tagName = json.getString("tag_name")
                val cleanVersion = tagName.removePrefix("v")
                val versionCode = getVersionCodeForTag(tagName)
                val releaseInfo = parseRelease(json, includeVersionCode = false).copy(versionCode = versionCode)
                cachedReleaseInfo = releaseInfo
                lastCheckTime = System.currentTimeMillis()
                appContext?.let { ctx ->
                    ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                        .putLong(KEY_LAST_CHECK, lastCheckTime)
                        .putString(KEY_CACHED_RELEASE, releaseToJson(releaseInfo).toString())
                        .apply()
                }
                releaseInfo
            }
        }

    private fun releaseToJson(release: ReleaseInfo): JSONObject = JSONObject().apply {
        put("tag_name", release.tagName)
        put("body", release.description)
        put("published_at", release.releaseDate)
        put("version_code", release.versionCode ?: 0)
        put("assets", JSONArray().apply {
            release.assets.forEach { asset ->
                put(JSONObject().apply {
                    put("name", asset.name)
                    put("browser_download_url", asset.downloadUrl)
                    put("size", asset.size)
                })
            }
        })
        // Preserve parsed architecture/variant by re-reading the asset name in parseAssets.
    }

    /** Fetch all releases from GitHub API (paginated). */
    suspend fun getAllReleases(forceRefresh: Boolean = false): Result<List<ReleaseInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (cachedAllReleases.isNotEmpty() && !forceRefresh) return@runCatching cachedAllReleases
                val releases = mutableListOf<ReleaseInfo>()
                var page = 1
                while (page <= 10) {
                    val json = JSONArray(getText("$GITHUB_API_BASE/releases?page=$page&per_page=30"))
                    if (json.length() == 0) break
                    for (i in 0 until json.length()) {
                        releases.add(parseRelease(json.getJSONObject(i), includeVersionCode = false))
                    }
                    page++
                }
                cachedAllReleases = releases
                releases
            }
        }

    /** Download URL for the current flavor and device ABI. Null on Izzy or no matching asset. */
    fun getDownloadUrlForCurrentVariant(releaseInfo: ReleaseInfo): String? =
        selectAssetForCurrentDevice(releaseInfo)?.downloadUrl

    /**
     * Check GitHub for a stable update. Without forceRefresh this uses the persisted 24-hour
     * cache, so a launch cannot hit GitHub more than once per day.
     */
    suspend fun checkForUpdate(forceRefresh: Boolean = false): Result<Pair<ReleaseInfo?, Boolean>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!isSelfUpdateAvailable()) return@runCatching (null to false)
                val now = System.currentTimeMillis()
                val cached = cachedReleaseInfo
                if (!forceRefresh && cached != null && lastCheckTime > 0 && now - lastCheckTime < CHECK_INTERVAL_MILLIS) {
                    val code = cached.versionCode
                        ?: throw UpdateException(UpdateErrorKind.SERVER, "The cached release has no versionCode")
                    return@runCatching cached to isUpdateAvailable(BuildConfig.VERSION_CODE, code)
                }
                val release = getLatestRelease(forceRefresh = true).getOrThrow()
                val code = release.versionCode
                    ?: throw UpdateException(UpdateErrorKind.SERVER, "The release has no versionCode")
                release to isUpdateAvailable(BuildConfig.VERSION_CODE, code)
            }
        }

    /** Get the latest release info (cached). */
    fun getCachedLatestRelease(): ReleaseInfo? = cachedReleaseInfo

    internal fun rateLimitRetryLabel(retryAfterSeconds: Long?): String {
        if (retryAfterSeconds == null) return ""
        val minutes = (retryAfterSeconds + 59) / 60
        return if (minutes <= 1) "Try again in about a minute." else "Try again in about $minutes minutes."
    }
}
