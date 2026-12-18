package com.metrolist.music.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.metrolist.music.BuildConfig
import com.metrolist.music.R
import com.metrolist.music.constants.CheckForUpdatesKey
import com.metrolist.music.constants.UpdateNotificationsEnabledKey
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object UpdateNotifications {
    const val CHANNEL_ID = "updates"
    private const val NOTIFICATION_ID = 1001
    private const val PREFS_NAME = "huni_update_notifications"
    private const val KEY_NOTIFIED_VERSION = "notified_version"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.update_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.update_channel_desc)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Post one summary notification for a new version. The same version is never
     * notified twice, so dismissing a notification is respected.
     */
    fun post(
        context: Context,
        versionName: String,
        downloadUrl: String,
        summary: String? = null,
        changelogUrl: String? = null,
    ) {
        ensureChannel(context)
        if (!canPost(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_NOTIFIED_VERSION, null) == versionName) return
        prefs.edit().putString(KEY_NOTIFIED_VERSION, versionName).apply()

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl))
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val shortSummary = summary?.takeIf { it.isNotBlank() } ?: context.getString(R.string.update_available_message, versionName)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.update)
            .setContentTitle(context.getString(R.string.update_available_title))
            .setContentText(context.getString(R.string.update_available_message, versionName))
            .setStyle(NotificationCompat.BigTextStyle().bigText(shortSummary))
            .setContentIntent(pending)
            .setAutoCancel(true)
        if (!changelogUrl.isNullOrBlank()) {
            val changelogPending = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID + 1,
                Intent(Intent.ACTION_VIEW, Uri.parse(changelogUrl)),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, context.getString(R.string.view_changelog), changelogPending)
        }
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
    }
}

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!BuildConfig.UPDATER_AVAILABLE) return Result.success()

        val preferences = runCatching { applicationContext.dataStore.data.first() }
            .getOrElse { return Result.retry() }
        if (preferences[CheckForUpdatesKey] == false || preferences[UpdateNotificationsEnabledKey] == false) {
            return Result.success()
        }
        if (!UpdateNotifications.canPost(applicationContext)) return Result.success()

        val (release, hasUpdate) = Updater.checkForUpdate(forceRefresh = true)
            .getOrElse { return Result.retry() }
        if (!hasUpdate || release == null) return Result.success()

        val downloadUrl = Updater.getDownloadUrlForCurrentVariant(release) ?: return Result.success()
        val summary = ReleaseNotes.summarize(release.description, release.versionName)
        UpdateNotifications.post(
            context = applicationContext,
            versionName = release.versionName,
            downloadUrl = downloadUrl,
            summary = summary.summary,
            changelogUrl = "https://github.com/rxmdyrems/Huni.app/releases/tag/${release.tagName}",
        )
        return Result.success()
    }
}

object UpdateCheckScheduler {
    private const val UNIQUE_WORK_NAME = "huni-periodic-update-check"

    fun sync(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!BuildConfig.UPDATER_AVAILABLE || !enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
