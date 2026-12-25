package com.metrolist.music.ui.screens

import android.app.Activity
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.metrolist.music.R
import com.metrolist.music.constants.OnboardingDoneKey
import com.metrolist.music.constants.UserAvatarKey
import com.metrolist.music.constants.UserNameKey
import com.metrolist.music.ui.component.HuniAvatar
import com.metrolist.music.ui.component.HuniExpression
import com.metrolist.music.ui.component.HuniBuddy
import com.metrolist.music.ui.component.HuniPrimaryButton
import com.metrolist.music.ui.component.HuniSecondaryButton
import com.metrolist.music.ui.component.HuniWordmark
import com.metrolist.music.utils.AvatarStore
import com.metrolist.music.utils.HuniTrophies
import com.metrolist.music.utils.RewardPolicy
import com.metrolist.music.utils.UserAvatarImage
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.greetingForCurrentTime
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.safeDataStoreEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AvatarPreset(val id: String, val label: String, val drawable: Int)

private val avatarPresets = listOf(
    AvatarPreset("avatar_amber", "Amber bird", R.drawable.avatar_amber),
    AvatarPreset("avatar_violet", "Violet bird", R.drawable.avatar_violet),
    AvatarPreset("avatar_green", "Green bird", R.drawable.avatar_green),
    AvatarPreset("avatar_maroon", "Maroon bird", R.drawable.avatar_maroon),
    AvatarPreset("avatar_ocean", "Ocean bird", R.drawable.avatar_ocean),
    AvatarPreset("avatar_teal", "Teal bird", R.drawable.avatar_teal),
    AvatarPreset("avatar_rose", "Rose bird", R.drawable.avatar_rose),
    AvatarPreset("avatar_orange", "Orange bird", R.drawable.avatar_orange),
    AvatarPreset("avatar_indigo", "Indigo bird", R.drawable.avatar_indigo),
    AvatarPreset("avatar_slate", "Slate bird", R.drawable.avatar_slate),
    AvatarPreset("avatar_mint", "Mint bird", R.drawable.avatar_mint),
    AvatarPreset("avatar_coral", "Coral bird", R.drawable.avatar_coral),
)
private val placeholders = listOf("Music lover", "Listener", "Friend")

fun sanitizeProfileName(value: String): String =
    value.replace(Regex("<[^>]*>"), "").filterNot(Char::isISOControl).trim().take(20)

fun placeholderForEmptyName(index: Int = 0): String = placeholders[index.coerceIn(placeholders.indices)]

@Composable
fun OnboardingScreen(onFinished: () -> Unit, replay: Boolean = false) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val animationsEnabled = rememberSystemAnimationsEnabled()
    var page by rememberSaveable { mutableIntStateOf(0) }
    var transitionDirection by remember { mutableIntStateOf(1) }
    var transitioning by remember { mutableStateOf(false) }
    var greetingRefresh by remember { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    val avatarPreference = rememberPreference(UserAvatarKey, "avatar_amber")
    val avatarId by avatarPreference
    var settingUp by remember { mutableStateOf(false) }
    var avatarSaving by remember { mutableStateOf(false) }
    var photoSelectionError by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val avatarStore = remember(context) { AvatarStore(context.filesDir) }
    LaunchedEffect(replay) {
        if (replay) {
            val storedName = withContext(Dispatchers.IO) { context.dataStore.data.first()[UserNameKey] }
            if (!storedName.isNullOrBlank()) name = sanitizeProfileName(storedName)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && !avatarSaving) {
            avatarSaving = true
            photoSelectionError = false
            val previousAvatarId = avatarId
            scope.launch(Dispatchers.IO) {
                val saved = runCatching {
                    val previousPhoto = avatarStore.snapshot()
                    val stored = avatarStore.replace(uri) { context.contentResolver.openInputStream(it) }
                    if (stored) {
                        val nextAvatarId = AvatarStore.nextCustomAvatarId(
                            AvatarStore.fallbackPreset(previousAvatarId),
                            previousAvatarId,
                        )
                        val persisted = context.safeDataStoreEdit { it[UserAvatarKey] = nextAvatarId }
                        if (!persisted) runCatching { avatarStore.restore(previousPhoto) }
                        persisted
                    } else false
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    avatarSaving = false
                    photoSelectionError = !saved
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) greetingRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(page, animationsEnabled) {
        if (transitioning) {
            if (animationsEnabled) kotlinx.coroutines.delay(260)
            transitioning = false
        }
    }

    fun goToPage(targetPage: Int) {
        if (transitioning || settingUp) return
        val target = targetPage.coerceIn(0, 4)
        if (target != page) {
            transitionDirection = if (target > page) 1 else -1
            transitioning = true
            page = target
        }
    }

    val greeting = remember(greetingRefresh, name) {
        greetingForCurrentTime(name.ifBlank { placeholderForEmptyName() })
    }

    fun finish(skip: Boolean = false) {
        if (avatarSaving || settingUp) return
        if (replay) {
            // Replaying the welcome pages never changes the saved name, avatar or points.
            onFinished()
            return
        }
        settingUp = true
        val clean = if (skip && name.isBlank()) placeholderForEmptyName() else sanitizeProfileName(name).ifBlank { placeholderForEmptyName() }
        scope.launch {
            val chosenAvatar = context.dataStore.data.first()[UserAvatarKey] ?: "avatar_amber"
            val persisted = context.safeDataStoreEdit {
                it[UserNameKey] = clean
                it[UserAvatarKey] = chosenAvatar
                it[OnboardingDoneKey] = true
            }
            if (persisted) {
                if (!AvatarStore.isCustomAvatarId(chosenAvatar)) avatarStore.remove()
                withContext(Dispatchers.Main) { onFinished() }
            } else {
                settingUp = false
            }
        }
    }

    BackHandler {
        if (settingUp) return@BackHandler
        if (page > 0) goToPage(page - 1) else if (replay) onFinished() else (context as? Activity)?.finish()
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (settingUp) {
            FirstRunSetupContent(
                animationsEnabled = animationsEnabled,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(Modifier.width(56.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { index ->
                            Box(
                                Modifier
                                    .size(width = if (page == index) 22.dp else 8.dp, height = 8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (page == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            )
                        }
                    }
                    TextButton(onClick = { finish(skip = true) }, enabled = !transitioning && !avatarSaving) { Text(if (replay) "Close" else "Skip") }
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(page, transitioning, settingUp) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var horizontal = 0f
                                var vertical = 0f
                                var childConsumed = down.isConsumed
                                val pointer = down.id
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointer } ?: event.changes.first()
                                    val movement = change.position - change.previousPosition
                                    childConsumed = childConsumed || change.isConsumed
                                    horizontal += movement.x
                                    vertical += movement.y
                                    if (!change.pressed) break
                                } while (true)
                                val threshold = with(density) { 100.dp.toPx() }
                                if (!childConsumed && !transitioning && kotlin.math.abs(horizontal) >= threshold && kotlin.math.abs(horizontal) > kotlin.math.abs(vertical)) {
                                    goToPage(if (horizontal < 0) page + 1 else page - 1)
                                }
                            }
                        },
                ) {
                    AnimatedContent(
                        modifier = Modifier.fillMaxSize(),
                        targetState = page,
                        transitionSpec = {
                            val direction = transitionDirection
                            val duration = if (animationsEnabled) 220 else 0
                            (slideInHorizontally(tween(duration)) { width -> direction * width } + fadeIn(tween(duration))) togetherWith
                                (slideOutHorizontally(tween(duration)) { width -> -direction * width } + fadeOut(tween(duration)))
                        },
                        label = "onboarding-page-transition",
                    ) { targetPage ->
                        when (targetPage) {
                            0 -> WelcomePage()
                            1 -> EarnPage()
                            2 -> MakeItYoursPage(avatarId)
                            3 -> NamePage(name, greeting, onChange = { name = sanitizeProfileName(it) })
                            else -> AvatarPage(
                                selected = avatarId,
                                enabled = !avatarSaving,
                                photoSelectionError = photoSelectionError,
                                onSelected = { selected ->
                                    if (selected != avatarId && !avatarSaving) {
                                        avatarSaving = true
                                        photoSelectionError = false
                                        scope.launch(Dispatchers.IO) {
                                            val persisted = context.safeDataStoreEdit { it[UserAvatarKey] = selected }
                                            if (persisted) avatarStore.selectPreset()
                                            withContext(Dispatchers.Main) { avatarSaving = false }
                                        }
                                    }
                                },
                                onUpload = {
                                    if (!avatarSaving) {
                                        photoSelectionError = false
                                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                },
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HuniSecondaryButton(
                        text = if (page == 0) (if (replay) "Close" else "Skip") else "Back",
                        modifier = Modifier.weight(1f),
                        enabled = !transitioning && !avatarSaving,
                        onClick = { if (page > 0) goToPage(page - 1) else finish(skip = true) },
                    )
                    HuniPrimaryButton(
                        text = when (page) { 0 -> "Get started"; 1, 2, 3 -> "Next"; else -> if (replay) "Done" else "Finish" },
                        modifier = Modifier.weight(1f),
                        enabled = !transitioning && !avatarSaving,
                        onClick = { if (page < 4) goToPage(page + 1) else finish() },
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HuniBuddy(
            expression = HuniExpression.SINGING,
            size = 188.dp,
            contentDescription = "Huni mascot",
            reactToPlayback = false,
            idleSleep = false,
        )
        Spacer(Modifier.height(24.dp))
        HuniWordmark(fontSize = 34)
        Spacer(Modifier.height(16.dp))
        Text("Welcome to Huni", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Your music, close and simple.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EarnPage() {
    val streakEntries = remember {
        RewardPolicy.streakMilestones.mapNotNull { days ->
            RewardPolicy.streakPoints[days]?.let { days to it }
        }
    }
    val streakLabels = mutableListOf<String>()
    streakEntries.forEach { (days, points) ->
        val dayLabel = pluralStringResource(R.plurals.reward_days, days, days)
        streakLabels.add("$dayLabel: +$points")
    }
    val streakSummary = streakLabels.joinToString(", ")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_earn_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.onboarding_earn_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        EarnInfoRow(
            icon = R.drawable.music_note,
            title = stringResource(R.string.onboarding_earn_listen_title),
            body = stringResource(
                R.string.onboarding_earn_listen_body,
                RewardPolicy.POINTS_PER_LISTENED_TRACK_PER_UTC_DAY,
                (RewardPolicy.MIN_LISTENING_DURATION_MS / 1000L).toInt(),
            ),
        )
        EarnInfoRow(
            icon = R.drawable.download,
            title = stringResource(R.string.onboarding_earn_download_title),
            body = stringResource(R.string.onboarding_earn_download_body, RewardPolicy.POINTS_PER_SUCCESSFUL_DOWNLOAD),
        )
        EarnInfoRow(
            icon = R.drawable.ic_star,
            title = stringResource(R.string.onboarding_earn_streak_title),
            body = stringResource(R.string.onboarding_earn_streak_body, streakSummary),
            preserveColors = true,
        )
        Text(
            text = stringResource(R.string.onboarding_earn_medals_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HuniTrophies.all.forEach { trophy ->
                Column(
                    modifier = Modifier.width(64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Image(
                        painter = painterResource(trophy.drawableRes),
                        contentDescription = stringResource(trophy.titleRes),
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = trophy.streakDays?.let { days ->
                            pluralStringResource(R.plurals.reward_days, days, days)
                        } ?: stringResource(trophy.titleRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
private fun MakeItYoursPage(avatarId: String) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Make it yours",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Dress up your bird and pick a background.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        HuniAvatar(
            avatarId = avatarId,
            hatId = "hat_cyber_ears",
            glassesId = "glasses_shades",
            frameId = "frame_neon_edge",
            contentDescription = "Huni wearing a sample hat, glasses and frame",
            modifier = Modifier.size(108.dp),
        )
        EarnInfoRow(
            icon = R.drawable.crown,
            title = "Hats, glasses and frames",
            body = "Pick one hat, one frame and one background free. Other items cost 50 to 250 points. Glasses cost points.",
        )
        EarnInfoRow(
            icon = R.drawable.ic_trophy,
            title = "Streak frames",
            body = "Reach 3, 7, 14, 30 or 100 days, then claim the matching frame.",
        )
        EarnInfoRow(
            icon = R.drawable.music_note,
            title = "Player chat bubbles",
            body = "Huni says a short line now and then. Turn bubbles off in Settings.",
        )
        Text(
            text = "Find them in Settings > Accessories.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EarnInfoRow(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    preserveColors: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (preserveColors) Color.Unspecified else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NamePage(name: String, greeting: String, onChange: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HuniBuddy(
            expression = HuniExpression.CURIOUS,
            size = 96.dp,
            contentDescription = null,
            reactToPlayback = false,
            idleSleep = false,
        )
        Text("What should we call you?", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text("A name or nickname is fine.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = name,
            onValueChange = onChange,
            label = { Text("Name or nickname") },
            singleLine = true,
            supportingText = { Text("${name.length}/20") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
        )
        Text(
            greeting,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AvatarPage(
    selected: String,
    enabled: Boolean,
    photoSelectionError: Boolean,
    onSelected: (String) -> Unit,
    onUpload: () -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 2.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Pick your bird", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(
                    "Photos never leave this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(avatarPresets, key = { it.id }) { preset ->
            AvatarChoice(
                preset = preset,
                selected = selected == preset.id,
                enabled = enabled,
                onClick = { onSelected(preset.id) },
            )
        }
        if (AvatarStore.isCustomAvatarId(selected)) {
            item(key = "custom", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HuniAvatar(selected, Modifier.size(44.dp), contentDescription = "Your uploaded photo")
                    Text("Your photo", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Icon(painterResource(R.drawable.check), contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item(key = "upload", span = { GridItemSpan(maxLineSpan) }) {
            OutlinedButton(enabled = enabled, onClick = onUpload, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Upload a photo")
            }
        }
        if (photoSelectionError) {
            item(key = "photoError", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.onboarding_photo_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (!enabled) {
            item(key = "saving", span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(" Saving avatar…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AvatarChoice(preset: AvatarPreset, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).padding(2.dp).selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(26.dp),
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            HuniAvatar(
                avatarId = preset.id,
                contentDescription = preset.label,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (selected) {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp).size(24.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 2.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.check), contentDescription = "${preset.label} selected", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
