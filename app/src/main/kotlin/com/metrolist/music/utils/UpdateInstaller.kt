package com.metrolist.music.utils

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.metrolist.music.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface UpdateInstallState {
    data object Idle : UpdateInstallState
    data class Downloading(
        val release: ReleaseInfo,
        val asset: ReleaseAsset,
        val downloaded: Long,
        val total: Long,
    ) : UpdateInstallState {
        val progress: Float?
            get() = if (total > 0) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
    }
    data class Verifying(val release: ReleaseInfo) : UpdateInstallState
    data class NeedsPermission(val release: ReleaseInfo) : UpdateInstallState
    data class Installing(val release: ReleaseInfo) : UpdateInstallState
    data class Installed(val release: ReleaseInfo) : UpdateInstallState
    data class Cancelled(val release: ReleaseInfo) : UpdateInstallState
    data class Failed(
        val release: ReleaseInfo?,
        val kind: UpdateErrorKind,
        val detail: String,
    ) : UpdateInstallState
}

/**
 * Downloads and verifies update APKs inside the app, then hands them to Android's
 * PackageInstaller. No step uploads data or embeds a GitHub token.
 */
object UpdateInstaller {
    const val ACTION_INSTALL_STATUS = "com.metrolist.music.action.UPDATE_INSTALL_STATUS"
    private const val INSTALL_REQUEST_CODE = 4301
    private const val MIN_FREE_BYTES = 32L * 1024 * 1024
    private const val PROGRESS_STEP_BYTES = 256L * 1024

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateInstallState>(UpdateInstallState.Idle)
    val state: StateFlow<UpdateInstallState> = _state.asStateFlow()

    private var downloadJob: Job? = null
    private var currentRelease: ReleaseInfo? = null
    private var downloadedFile: File? = null
    private var receiverRegistered = false

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != ACTION_INSTALL_STATUS) return
            val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
            val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
            val release = currentRelease
            when (status) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    @Suppress("DEPRECATION")
                    val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                    if (confirm == null) {
                        _state.value = UpdateInstallState.Failed(
                            release,
                            UpdateErrorKind.INSTALL,
                            "Android did not return an install confirmation screen.",
                        )
                    } else {
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(confirm) }.onFailure { error ->
                            _state.value = UpdateInstallState.Failed(
                                release,
                                UpdateErrorKind.INSTALL,
                                "Could not open the Android install screen: ${error.message ?: error.javaClass.simpleName}",
                            )
                        }
                    }
                }
                PackageInstaller.STATUS_SUCCESS -> {
                    deleteCachedApk()
                    if (release != null) _state.value = UpdateInstallState.Installed(release)
                    else _state.value = UpdateInstallState.Idle
                }
                else -> {
                    val kind = when (status) {
                        PackageInstaller.STATUS_FAILURE_ABORTED -> UpdateErrorKind.INSTALL
                        PackageInstaller.STATUS_FAILURE_BLOCKED -> UpdateErrorKind.PERMISSION
                        PackageInstaller.STATUS_FAILURE_STORAGE -> UpdateErrorKind.STORAGE
                        PackageInstaller.STATUS_FAILURE_INVALID -> UpdateErrorKind.INVALID_APK
                        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> UpdateErrorKind.INVALID_APK
                        else -> UpdateErrorKind.INSTALL
                    }
                    _state.value = UpdateInstallState.Failed(
                        release,
                        kind,
                        message?.takeIf { it.isNotBlank() } ?: "Install failed (code $status)",
                    )
                }
            }
        }
    }

    private fun registerReceiver(context: Context) {
        if (receiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                context,
                statusReceiver,
                IntentFilter(ACTION_INSTALL_STATUS),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    fun startDownload(context: Context, release: ReleaseInfo) {
        if (!Updater.isSelfUpdateAvailable()) {
            _state.value = UpdateInstallState.Failed(
                release,
                UpdateErrorKind.DISABLED,
                UpdateErrorKind.DISABLED.userMessage(),
            )
            return
        }
        val appContext = context.applicationContext
        lastContext = appContext
        registerReceiver(appContext)
        downloadJob?.cancel()
        val asset = Updater.selectAssetForCurrentDevice(release)
        if (asset == null) {
            _state.value = UpdateInstallState.Failed(
                release,
                UpdateErrorKind.NO_ASSET,
                UpdateErrorKind.NO_ASSET.userMessage(),
            )
            return
        }
        currentRelease = release
        downloadedFile = null
        val cached = validCachedApk(appContext, release)
        if (cached != null) {
            // Reuse a previously downloaded, still valid APK instead of downloading it again.
            downloadedFile = cached
            _state.value = UpdateInstallState.Verifying(release)
            downloadJob = scope.launch { installFromCachedApk(appContext, release, cached) }
            return
        }
        _state.value = UpdateInstallState.Downloading(release, asset, 0L, asset.size)
        downloadJob = scope.launch {
            downloadVerifyAndStartInstall(appContext, release, asset)
        }
    }

    fun cancelDownload() {
        val release = currentRelease ?: return
        downloadJob?.cancel()
        downloadJob = null
        deleteCachedApk()
        if (_state.value is UpdateInstallState.Downloading || _state.value is UpdateInstallState.Verifying) {
            _state.value = UpdateInstallState.Cancelled(release)
        }
    }

    /** Retries install without downloading again when a verified APK is still cached. */
    fun retry(context: Context) {
        val release = currentRelease ?: return
        val appContext = context.applicationContext
        registerReceiver(appContext)
        val cached = downloadedFile?.takeIf { it.isFile }?.takeIf { fileIsValidFor(appContext, it, release) }
            ?: validCachedApk(appContext, release)
        if (cached != null) {
            downloadJob?.cancel()
            downloadJob = null
            downloadedFile = cached
            _state.value = UpdateInstallState.Verifying(release)
            downloadJob = scope.launch { installFromCachedApk(appContext, release, cached) }
        } else {
            startDownload(context, release)
        }
    }

    fun installDownloaded(context: Context) {
        val release = currentRelease ?: Updater.getCachedLatestRelease() ?: return
        val appContext = context.applicationContext
        val file = downloadedFile?.takeIf { it.isFile }?.takeIf { fileIsValidFor(appContext, it, release) }
            ?: validCachedApk(appContext, release)
            ?: return
        downloadedFile = file
        if (!canInstallPackages(context)) {
            _state.value = UpdateInstallState.NeedsPermission(release)
            return
        }
        _state.value = UpdateInstallState.Installing(release)
        scope.launch {
            try {
                install(context, release, file)
            } catch (e: UpdateException) {
                _state.value = UpdateInstallState.Failed(release, e.kind, e.message ?: e.kind.userMessage())
            } catch (e: Exception) {
                _state.value = UpdateInstallState.Failed(
                    release,
                    UpdateErrorKind.INSTALL,
                    e.message ?: UpdateErrorKind.INSTALL.userMessage(),
                )
            }
        }
    }

    private fun updatesDir(context: Context): File = File(context.cacheDir, "updates").apply { mkdirs() }

    private fun apkFile(context: Context, release: ReleaseInfo): File =
        File(updatesDir(context), "Huni-${release.versionName}.apk")

    private fun metaFile(context: Context, release: ReleaseInfo): File =
        File(updatesDir(context), "Huni-${release.versionName}.apk.meta")

    private fun saveMeta(context: Context, release: ReleaseInfo) {
        runCatching { metaFile(context, release).writeText(release.versionCode?.toString().orEmpty()) }
    }

    private fun deleteCachedApk(release: ReleaseInfo? = currentRelease) {
        val appContext = lastContext
        if (release != null && appContext != null) {
            metaFile(appContext, release).delete()
        }
        downloadedFile?.delete()
        downloadedFile = null
    }

    private var lastContext: Context? = null

    private fun fileIsValidFor(context: Context, file: File, release: ReleaseInfo): Boolean =
        file.isFile && file.length() > 0 && runCatching { verifyApk(context, file, release) }.isSuccess

    /** Returns the cached APK only when it still matches this release, package and signing key. */
    private fun validCachedApk(context: Context, release: ReleaseInfo): File? {
        val file = apkFile(context, release)
        return file.takeIf { fileIsValidFor(context, it, release) }
    }

    private suspend fun installFromCachedApk(context: Context, release: ReleaseInfo, file: File) {
        try {
            if (canInstallPackages(context)) {
                _state.value = UpdateInstallState.Installing(release)
                install(context, release, file)
            } else {
                _state.value = UpdateInstallState.NeedsPermission(release)
            }
        } catch (e: UpdateException) {
            _state.value = UpdateInstallState.Failed(release, e.kind, e.message ?: e.kind.userMessage())
        } catch (e: Exception) {
            _state.value = UpdateInstallState.Failed(
                release,
                UpdateErrorKind.INSTALL,
                e.message ?: UpdateErrorKind.INSTALL.userMessage(),
            )
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Clears any finished/error state and removes a pending download. */
    fun dismiss() {
        val current = _state.value
        if (current is UpdateInstallState.Downloading ||
            current is UpdateInstallState.Verifying ||
            current is UpdateInstallState.Installing
        ) {
            return
        }
        if (current !is UpdateInstallState.Installed) {
            deleteCachedApk(current.releaseOrNull() ?: currentRelease)
        }
        downloadedFile = null
        currentRelease = null
        _state.value = UpdateInstallState.Idle
    }

    private fun UpdateInstallState.releaseOrNull(): ReleaseInfo? = when (this) {
        is UpdateInstallState.Downloading -> release
        is UpdateInstallState.Verifying -> release
        is UpdateInstallState.NeedsPermission -> release
        is UpdateInstallState.Installing -> release
        is UpdateInstallState.Installed -> release
        is UpdateInstallState.Cancelled -> release
        is UpdateInstallState.Failed -> release
        UpdateInstallState.Idle -> null
    }

    private suspend fun downloadVerifyAndStartInstall(
        context: Context,
        release: ReleaseInfo,
        asset: ReleaseAsset,
    ) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "Huni-${release.versionName}.apk")
        var temp: File? = null
        try {
            checkStorage(dir, asset.size)
            val tempFile = File(dir, "Huni-${release.versionName}.apk.part")
            temp = tempFile
            tempFile.delete()
            _state.value = UpdateInstallState.Downloading(release, asset, 0L, asset.size)

            downloadToFile(asset, tempFile) { downloaded, total ->
                _state.value = UpdateInstallState.Downloading(release, asset, downloaded, total)
            }

            _state.value = UpdateInstallState.Verifying(release)
            verifyChecksum(asset, tempFile)
            verifyApk(context, tempFile, release)
            if (target.exists()) target.delete()
            if (!tempFile.renameTo(target)) {
                tempFile.copyTo(target, overwrite = true)
                tempFile.delete()
            }
            temp = null
            downloadedFile = target
            currentRelease = release
            saveMeta(context, release)

            if (canInstallPackages(context)) {
                _state.value = UpdateInstallState.Installing(release)
                install(context, release, target)
            } else {
                _state.value = UpdateInstallState.NeedsPermission(release)
            }
        } catch (cancelled: CancellationException) {
            temp?.delete()
            deleteCachedApk(release)
            _state.value = UpdateInstallState.Cancelled(release)
            throw cancelled
        } catch (e: UpdateException) {
            temp?.delete()
            // Keep a verified APK after an installer/permission problem so Retry does not download it again.
            val keepValid = (e.kind == UpdateErrorKind.INSTALL || e.kind == UpdateErrorKind.PERMISSION) &&
                downloadedFile?.let { file -> fileIsValidFor(context, file, release) } == true
            if (!keepValid) deleteCachedApk(release)
            _state.value = UpdateInstallState.Failed(
                release,
                e.kind,
                if (e.kind == UpdateErrorKind.RATE_LIMITED) {
                    (e.message ?: e.kind.userMessage()) + " " + Updater.rateLimitRetryLabel(e.retryAfterSeconds)
                } else {
                    e.message?.takeIf { it.isNotBlank() } ?: e.kind.userMessage()
                },
            )
        } catch (e: IOException) {
            temp?.delete()
            val keepValid = downloadedFile?.let { file -> fileIsValidFor(context, file, release) } == true
            if (!keepValid) deleteCachedApk(release)
            val message = e.message.orEmpty()
            val kind = if (message.contains("ENOSPC", true) || message.contains("No space", true)) {
                UpdateErrorKind.STORAGE
            } else {
                UpdateErrorKind.DOWNLOAD
            }
            _state.value = UpdateInstallState.Failed(release, kind, kind.userMessage())
        } catch (e: Exception) {
            temp?.delete()
            val keepValid = downloadedFile?.let { file -> fileIsValidFor(context, file, release) } == true
            if (!keepValid) deleteCachedApk(release)
            _state.value = UpdateInstallState.Failed(
                release,
                UpdateErrorKind.INSTALL,
                e.message?.takeIf { it.isNotBlank() } ?: UpdateErrorKind.INSTALL.userMessage(),
            )
        }
    }

    private fun checkStorage(dir: File, required: Long) {
        val available = StatFs(dir.path).availableBytes
        if (required > 0 && available < required + MIN_FREE_BYTES) {
            throw UpdateException(UpdateErrorKind.STORAGE, UpdateErrorKind.STORAGE.userMessage())
        }
    }

    private fun request(url: String): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", "Huni/${BuildConfig.VERSION_NAME} (Android)")
            .build()

    private fun downloadToFile(
        asset: ReleaseAsset,
        target: File,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ) {
        val response = try {
            http.newCall(request(asset.downloadUrl)).execute()
        } catch (e: IOException) {
            val message = e.message.orEmpty()
            if (message.contains("ENOSPC", true) || message.contains("No space", true)) {
                throw UpdateException(UpdateErrorKind.STORAGE, UpdateErrorKind.STORAGE.userMessage())
            }
            throw UpdateException(UpdateErrorKind.OFFLINE, UpdateErrorKind.OFFLINE.userMessage())
        }
        response.use { res ->
            if (!res.isSuccessful) {
                throw UpdateException(UpdateErrorKind.DOWNLOAD, "Download failed (HTTP ${res.code})")
            }
            val body = res.body ?: throw UpdateException(UpdateErrorKind.DOWNLOAD, UpdateErrorKind.DOWNLOAD.userMessage())
            val total = body.contentLength().takeIf { it > 0 } ?: asset.size
            if (total > 0) checkStorage(target.parentFile ?: target, total)
            var downloaded = 0L
            var lastReported = 0L
            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= PROGRESS_STEP_BYTES) {
                            lastReported = downloaded
                            onProgress(downloaded, total)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(downloaded, total)
            if (asset.size > 0 && downloaded != asset.size) {
                throw UpdateException(
                    UpdateErrorKind.DOWNLOAD,
                    "Download size did not match the release (${downloaded} of ${asset.size} bytes).",
                )
            }
        }
    }

    private fun verifyChecksum(asset: ReleaseAsset, file: File) {
        val checksumText = try {
            http.newCall(request("${asset.downloadUrl}.sha256")).execute().use { res ->
                if (!res.isSuccessful) {
                    throw UpdateException(UpdateErrorKind.CHECKSUM, UpdateErrorKind.CHECKSUM.userMessage())
                }
                res.body?.string().orEmpty()
            }
        } catch (e: IOException) {
            throw UpdateException(UpdateErrorKind.OFFLINE, "Could not download the update checksum.")
        }
        val expected = checksumText.trim().substringBefore(' ').substringBefore('\t').lowercase()
        if (!expected.matches(Regex("[0-9a-f]{64}"))) {
            throw UpdateException(UpdateErrorKind.CHECKSUM, UpdateErrorKind.CHECKSUM.userMessage())
        }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (actual != expected) {
            throw UpdateException(UpdateErrorKind.CHECKSUM, UpdateErrorKind.CHECKSUM.userMessage())
        }
    }

    private fun verifyApk(context: Context, file: File, release: ReleaseInfo) {
        val pm = context.packageManager
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        }
        val archive = pm.getPackageArchiveInfo(file.absolutePath, flag)
            ?: throw UpdateException(UpdateErrorKind.INVALID_APK, UpdateErrorKind.INVALID_APK.userMessage())
        if (archive.packageName != context.packageName) {
            throw UpdateException(
                UpdateErrorKind.INVALID_APK,
                "The downloaded APK has package ${archive.packageName}, not ${context.packageName}.",
            )
        }
        val archiveVersion = Updater.versionCode(archive)
        if (archiveVersion <= BuildConfig.VERSION_CODE.toLong()) {
            throw UpdateException(
                UpdateErrorKind.VERSION,
                "Downloaded version code $archiveVersion is not higher than installed ${BuildConfig.VERSION_CODE}.",
            )
        }
        val expectedReleaseVersion = release.versionCode
        if (expectedReleaseVersion != null && archiveVersion != expectedReleaseVersion.toLong()) {
            throw UpdateException(
                UpdateErrorKind.VERSION,
                "Downloaded version code $archiveVersion does not match the release version code $expectedReleaseVersion.",
            )
        }
        val installed = pm.getPackageInfo(context.packageName, flag)
        val installedCerts = signingCertificates(installed)
        val archiveCerts = signingCertificates(archive)
        if (installedCerts.isEmpty() || archiveCerts.isEmpty() || installedCerts != archiveCerts) {
            throw UpdateException(UpdateErrorKind.SIGNATURE, UpdateErrorKind.SIGNATURE.userMessage())
        }
    }

    private fun signingCertificates(info: android.content.pm.PackageInfo): Set<String> {
        val signatures: Array<Signature>? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION") info.signatures
            }
        return signatures.orEmpty().map { signature ->
            MessageDigest.getInstance("SHA-256")
                .digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun install(context: Context, release: ReleaseInfo, file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setSize(file.length())
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("Huni-${release.versionName}.apk", 0, file.length()).use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                    session.fsync(output)
                }
                val statusIntent = Intent(ACTION_INSTALL_STATUS).setPackage(context.packageName)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pending = PendingIntent.getBroadcast(context, INSTALL_REQUEST_CODE, statusIntent, flags)
                session.commit(pending.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw UpdateException(
                UpdateErrorKind.INSTALL,
                "Could not start the Android installer: ${e.message ?: e.javaClass.simpleName}",
            )
        }
    }
}
