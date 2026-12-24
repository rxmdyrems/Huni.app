package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.CheckForUpdatesKey
import com.metrolist.music.constants.UpdateNotificationsEnabledKey
import com.metrolist.music.ui.component.HuniSwitch
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.ReleaseInfo
import com.metrolist.music.utils.ReleaseNotes
import com.metrolist.music.utils.UpdateErrorKind
import com.metrolist.music.utils.UpdateException
import com.metrolist.music.utils.UpdateInstaller
import com.metrolist.music.utils.Updater
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.userMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdaterScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (checkForUpdates, onCheckForUpdatesChange) = rememberPreference(CheckForUpdatesKey, true)
    val (notifications, onNotificationsChange) = rememberPreference(UpdateNotificationsEnabledKey, true)
    var checking by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var available by remember { mutableStateOf(false) }
    var showPrompt by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastChecked by remember { mutableStateOf<Long?>(Updater.lastCheckTime.takeIf { it > 0 }) }
    val selfUpdate = BuildConfig.UPDATER_AVAILABLE && BuildConfig.FLAVOR != "izzy"

    fun check(force: Boolean) {
        if (checking || !selfUpdate) return
        scope.launch {
            checking = true
            error = null
            val result = withContext(Dispatchers.IO) { Updater.checkForUpdate(forceRefresh = force) }
            result.onSuccess { (info, update) ->
                release = info
                available = update
                showPrompt = update
                lastChecked = Updater.lastCheckTime
            }.onFailure { failure ->
                val updateError = failure as? UpdateException
                error = if (updateError != null) {
                    updateError.kind.userMessage() + " " + Updater.rateLimitRetryLabel(updateError.retryAfterSeconds)
                } else {
                    UpdateErrorKind.SERVER.userMessage()
                }
                error = error?.trim()
            }
            checking = false
        }
    }
    LaunchedEffect(checkForUpdates, selfUpdate) { if (checkForUpdates && selfUpdate) check(false) }

    Column(
        modifier = Modifier.fillMaxWidth()
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        Spacer(Modifier.height(4.dp))
        Material3SettingsGroup(
            title = "Current version",
            items = listOf(
                Material3SettingsItem(
                    title = { Text("${BuildConfig.BASE_VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.FLAVOR}", maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    description = { Text("Package: ${BuildConfig.APPLICATION_ID}") },
                ),
            ),
        )
        Spacer(Modifier.height(16.dp))

        if (!selfUpdate) {
            Material3SettingsGroup(
                title = "Updates",
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.update),
                        title = { Text("Updates come from your app store", maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        description = { Text("This IzzyOnDroid build does not update itself. Use IzzyOnDroid or F-Droid to install new versions.") },
                    ),
                ),
            )
        } else {
            Material3SettingsGroup(
                title = "Update settings",
                items = listOf(
                    Material3SettingsItem(
                        title = { Text("Check for updates", maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        icon = painterResource(R.drawable.update),
                        trailingContent = { HuniSwitch(checked = checkForUpdates, onCheckedChange = onCheckForUpdatesChange) },
                        onClick = { onCheckForUpdatesChange(!checkForUpdates) },
                    ),
                    Material3SettingsItem(
                        title = { Text("Update notifications", maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        icon = painterResource(R.drawable.notification),
                        trailingContent = { HuniSwitch(checked = notifications, onCheckedChange = onNotificationsChange) },
                        onClick = { onNotificationsChange(!notifications) },
                    ),
                ),
            )
            Spacer(Modifier.height(16.dp))
            Material3SettingsGroup(
                title = "Updates",
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.refresh),
                        title = {
                            Text(
                                if (checking) "Checking for updates…"
                                else if (available && release != null) "Update available: v${release!!.versionName}"
                                else "Check for updates",
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        },
                        description = {
                            Text(
                                when {
                                    error != null -> error ?: ""
                                    !available && release != null -> "You're on the latest version (${BuildConfig.BASE_VERSION_NAME})"
                                    lastChecked != null -> "Last checked: ${DateFormat.getDateTimeInstance().format(Date(lastChecked!!))}"
                                    else -> "Checks GitHub once a day"
                                },
                            )
                        },
                        trailingContent = { if (checking) CircularProgressIndicator(Modifier.padding(end = 12.dp), strokeWidth = 2.dp) },
                        onClick = { check(true) },
                    ),
                ),
            )

            val currentRelease = release
            if (available && currentRelease != null && showPrompt) {
                val summary = ReleaseNotes.summarize(currentRelease.description, currentRelease.versionName)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Huni ${currentRelease.versionName} is available",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    summary.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                )
                if (summary.highlights.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        summary.highlights.joinToString("\n") { "• $it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    )
                }
                if (summary.fixes.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        summary.fixes.joinToString("\n") { "• $it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { UpdateInstaller.startDownload(context, currentRelease) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Update") }
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.TextButton(
                    onClick = { showPrompt = false },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Later") }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
    TopAppBar(title = {
        com.metrolist.music.ui.component.HuniScreenTitle(stringResource(R.string.updater))
    }, navigationIcon = {
        IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
            Icon(painterResource(R.drawable.arrow_back), null)
        }
    })
}
