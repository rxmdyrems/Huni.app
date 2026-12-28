package com.metrolist.music.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.UserAvatarKey
import com.metrolist.music.constants.UserNameKey
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.AppDataWiper
import com.metrolist.music.utils.AvatarStore
import com.metrolist.music.ui.component.HuniAvatar
import com.metrolist.music.ui.component.HuniBackground
import com.metrolist.music.ui.component.rememberCosmeticsSnapshot
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.safeDataStoreEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val avatarPresets = listOf(
    R.drawable.avatar_amber, R.drawable.avatar_violet, R.drawable.avatar_green, R.drawable.avatar_maroon,
    R.drawable.avatar_ocean, R.drawable.avatar_teal, R.drawable.avatar_rose, R.drawable.avatar_orange,
    R.drawable.avatar_indigo, R.drawable.avatar_slate, R.drawable.avatar_mint, R.drawable.avatar_coral,
)
private val avatarIds = listOf("avatar_amber", "avatar_violet", "avatar_green", "avatar_maroon", "avatar_ocean", "avatar_teal", "avatar_rose", "avatar_orange", "avatar_indigo", "avatar_slate", "avatar_mint", "avatar_coral")
private data class AboutLink(val title: String, val subtitle: String, val icon: Int, val url: String)
private val aboutLinks = listOf(
    AboutLink("Source code", "github.com/rxmdyrems/Huni.app", R.drawable.github, "https://github.com/rxmdyrems/Huni.app"),
    AboutLink("Changelog", "Release history and changes", R.drawable.delete_history, "https://github.com/rxmdyrems/Huni.app/blob/main/CHANGELOG.md"),
    AboutLink("License GPL v3", "GNU General Public License v3.0", R.drawable.balance_scale, "https://github.com/rxmdyrems/Huni.app/blob/main/LICENSE"),
    AboutLink("Report a bug", "Open an issue on GitHub", R.drawable.bug_report, "https://github.com/rxmdyrems/Huni.app/issues/new/choose"),
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AboutScreen(navController: NavController, scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val name by rememberPreference(UserNameKey, "Music lover")
    val avatar by rememberPreference(UserAvatarKey, "avatar_amber")
    var editName by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(name) }
    var photoSheet by remember { mutableStateOf(false) }
    var choosePreset by remember { mutableStateOf(false) }
    var launchGalleryAfterSheet by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    var deleteText by remember { mutableStateOf("") }
    var wiping by remember { mutableStateOf(false) }
    var wipeError by remember { mutableStateOf(false) }
    var coffeeSheet by remember { mutableStateOf(false) }
    val avatarStore = remember(context) { AvatarStore(context.filesDir) }
    val cosmetics = rememberCosmeticsSnapshot()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch(Dispatchers.IO) {
            val previousPhoto = try { avatarStore.snapshot() } catch (_: Exception) { return@launch }
            val replaced = runCatching { avatarStore.replace(uri) { context.contentResolver.openInputStream(it) } }.getOrDefault(false)
            if (replaced) {
                val nextAvatarId = AvatarStore.nextCustomAvatarId(AvatarStore.fallbackPreset(avatar), avatar)
                val persisted = runCatching { context.safeDataStoreEdit { it[UserAvatarKey] = nextAvatarId } }.getOrDefault(false)
                if (!persisted) runCatching { avatarStore.restore(previousPhoto) }
            }
        }
    }
    LaunchedEffect(photoSheet, launchGalleryAfterSheet) {
        if (!photoSheet && launchGalleryAfterSheet) {
            launchGalleryAfterSheet = false
            picker.launch("image/*")
        }
    }

    Box(Modifier.fillMaxSize()) {
    HuniBackground(backgroundId = cosmetics.equippedBackground, modifier = Modifier.matchParentSize())
    if (cosmetics.equippedBackground != null) {
        Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.74f)))
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        Spacer(Modifier.height(18.dp))
        HuniAvatar(
            avatarId = avatar,
            hatId = cosmetics.equippedHat,
            glassesId = cosmetics.equippedGlasses,
            frameId = cosmetics.equippedFrame,
            contentDescription = "Profile avatar",
            modifier = Modifier.size(116.dp),
            glowPulse = true,
        )
        Spacer(Modifier.height(10.dp))
        Text(name.ifBlank { "Music lover" }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text("Your music, your way.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(22.dp))
        SectionLabel("You")
        CardColumn {
            ActionRow(R.drawable.edit, "Edit name", "Change the name Huni uses for you") { nameDraft = name; editName = true }
            DividerRow()
            ActionRow(R.drawable.crown, stringResource(R.string.cosmetics), "Hats, glasses, frames and backgrounds") { navController.navigate("settings/cosmetics") }
            DividerRow()
            ActionRow(R.drawable.hide_image, "Photo", "Choose a gallery photo or Huni preset") {
                choosePreset = false
                photoSheet = true
            }
            DividerRow()
            ActionRow(R.drawable.delete, "Delete app data", "Erases everything saved on this phone", MaterialTheme.colorScheme.error) { deleteText = ""; deleteDialog = true }
        }
        Spacer(Modifier.height(24.dp)); SectionLabel("Developer"); Spacer(Modifier.height(10.dp))
        CardColumn {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.avatar_remy), "Remy Camiguel", Modifier.size(40.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) { Text("Remy Camiguel", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis); Text("Developer of Huni", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHighest) { Text(text = "${BuildConfig.VERSION_NAME} · Universal", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
            }
            DividerRow()
            ActionRow(R.drawable.buymeacoffee, "Buy me a coffee", "Optional support. Unlocks nothing.") { coffeeSheet = true }
            aboutLinks.forEachIndexed { i, link ->
                DividerRow(); ActionRow(link.icon, link.title, link.subtitle) { uriHandler.openUri(link.url) }
            }
        }
        Spacer(Modifier.height(24.dp)); SectionLabel("Built on"); Spacer(Modifier.height(10.dp))
        CardColumn { UpstreamRow("Metrolist / InnerTune", "GPL v3"); UpstreamRow("AndroidX Media3", "Apache 2.0"); UpstreamRow("Ktor, Coil, and Material 3", "Apache 2.0") }
        Spacer(Modifier.height(28.dp))
    }
    }

    if (coffeeSheet) ModalBottomSheet(
        onDismissRequest = { coffeeSheet = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Buy me a coffee", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                "Thank you for supporting Huni. It really helps!",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                "Support is optional and unlocks nothing. Please check the name before sending.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            SupportRow("GCash", "09463330110", "Remy Camiguel")
            SupportRow("MariBank", "13104448021", "Remy Camiguel")
        }
    }
    if (editName) AlertDialog(onDismissRequest = { editName = false }, title = { Text("Edit name") }, text = { OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it.take(20) }, label = { Text("Name") }, singleLine = true) }, confirmButton = { Button(onClick = { scope.launch { context.safeDataStoreEdit { it[UserNameKey] = nameDraft.trim().ifBlank { "Music lover" } } }; editName = false }) { Text("Save") } }, dismissButton = { TextButton(onClick = { editName = false }) { Text("Cancel") } })
    if (photoSheet) ModalBottomSheet(
        onDismissRequest = {
            photoSheet = false
            choosePreset = false
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (choosePreset) {
                Text("Choose a preset", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Pick a bird for your profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                avatarIds.chunked(4).forEach { rowIds ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowIds.forEach { id ->
                            val isSelected = avatar == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    .clickable {
                                        scope.launch(Dispatchers.IO) {
                                            if (context.safeDataStoreEdit { it[UserAvatarKey] = id }) avatarStore.selectPreset()
                                        }
                                        photoSheet = false
                                        choosePreset = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                HuniAvatar(
                                    avatarId = id,
                                    contentDescription = "Profile bird",
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                )
                                if (isSelected) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(22.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(painterResource(R.drawable.check), contentDescription = "Selected", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        repeat(4 - rowIds.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                Text("Photo", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = {
                    launchGalleryAfterSheet = true
                    photoSheet = false
                }) { Text("Pick from gallery") }
                TextButton(onClick = { choosePreset = true }) { Text("Choose preset") }
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) {
                        val fallback = AvatarStore.fallbackPreset(avatar)
                        if (context.safeDataStoreEdit { it[UserAvatarKey] = fallback }) avatarStore.remove()
                    }
                    photoSheet = false
                }) { Text("Remove") }
            }
        }
    }
    if (deleteDialog) AlertDialog(modifier = Modifier.padding(horizontal = 16.dp), properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = !wiping, dismissOnBackPress = !wiping), onDismissRequest = { if (!wiping) deleteDialog = false }, title = { Text("Delete all app data?") }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("This erases your settings, library, history, sign-ins, name and photo. Your own music files are not touched. Huni will restart and show the welcome pages again."); OutlinedTextField(value = deleteText, onValueChange = { deleteText = it }, label = { Text("Type DELETE to confirm") }, singleLine = true, modifier = Modifier.fillMaxWidth()); if (wiping) Text("Wiping your Huni data…", color = MaterialTheme.colorScheme.primary); if (wipeError) Text("Couldn't delete everything. Please try again.", color = MaterialTheme.colorScheme.error) } }, confirmButton = { Button(enabled = deleteText.trim().equals("DELETE", true) && !wiping, onClick = { wiping = true; scope.launch { val ok = AppDataWiper.wipe(context); if (ok) {
                                val activity = context as? android.app.Activity
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                if (launchIntent != null) {
                                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    context.startActivity(launchIntent)
                                    activity?.finishAffinity()
                                } else {
                                    wiping = false
                                    wipeError = true
                                }
                            } else { wiping = false; wipeError = true } } }) { Text("Delete everything") } }, dismissButton = { TextButton(enabled = !wiping, onClick = { deleteDialog = false }) { Text("Cancel") } })
    TopAppBar(
        title = { com.metrolist.music.ui.component.HuniScreenTitle(stringResource(R.string.about)) },
        navigationIcon = { IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) { Icon(painterResource(R.drawable.arrow_back), stringResource(R.string.cd_back)) } },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable private fun CardColumn(content: @Composable ColumnScope.() -> Unit) { Surface(Modifier.fillMaxWidth(), RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, content = { Column(content = content) }) }
@Composable private fun SectionLabel(text: String) { Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium) }
@Composable private fun DividerRow() { HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant) }
@Composable private fun ActionRow(icon: Int, title: String, subtitle: String, tint: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) { val rowTint = tint ?: MaterialTheme.colorScheme.onSurface; Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Icon(painter = painterResource(icon), contentDescription = null, tint = rowTint, modifier = Modifier.size(22.dp)); Column(Modifier.weight(1f)) { Text(title, color = rowTint, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis) } } }
@Composable private fun SupportRow(method: String, number: String, name: String) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(method, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(number, style = MaterialTheme.typography.titleMedium)
                Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(ClipData.newPlainText("$method number", number))
                copied = true
            }) { Text(if (copied) "Copied" else "Copy") }
        }
    }
}
@Composable private fun UpstreamRow(name: String, license: String) { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(name, Modifier.weight(1f)); Text(license, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) } }
