package com.metrolist.music.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.compose.foundation.layout.BoxWithConstraints
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.UserAvatarKey
import com.metrolist.music.ui.component.FreePicksPopup
import com.metrolist.music.ui.component.HuniAvatar
import com.metrolist.music.ui.component.HuniBackground
import com.metrolist.music.ui.component.HuniScreenTitle
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.screens.rememberSystemAnimationsEnabled
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.BackgroundStore
import com.metrolist.music.utils.CosmeticActionResult
import com.metrolist.music.utils.CosmeticCategory
import com.metrolist.music.utils.CosmeticItem
import com.metrolist.music.utils.CosmeticCatalog
import com.metrolist.music.utils.CosmeticsSnapshot
import com.metrolist.music.utils.CustomBackground
import com.metrolist.music.utils.RewardsSnapshot
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.RewardsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val categories = listOf(
    CosmeticCategory.HAT,
    CosmeticCategory.GLASSES,
    CosmeticCategory.FRAME,
    CosmeticCategory.BACKGROUND,
    CosmeticCategory.STREAK_FRAME,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CosmeticsScreen(
    navController: NavController,
    initialCategory: CosmeticCategory? = null,
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rewards by viewModel.snapshot.collectAsStateWithLifecycle()
    val cosmetics by viewModel.cosmetics.collectAsStateWithLifecycle()
    val avatarId by rememberPreference(UserAvatarKey, "avatar_amber")
    val backgroundStore = remember(context) { BackgroundStore(context.filesDir) }
    var category by rememberSaveable { mutableStateOf(initialCategory ?: CosmeticCategory.HAT) }
    var showFreePicker by remember { mutableStateOf(false) }
    var confirmItem by remember { mutableStateOf<CosmeticItem?>(null) }
    var claimedItem by remember { mutableStateOf<CosmeticItem?>(null) }
    var pendingItem by remember { mutableStateOf<CosmeticItem?>(null) }
    var customVersion by remember { mutableIntStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val saved = backgroundStore.replace(uri) { context.contentResolver.openInputStream(it) }
                if (saved) viewModel.equipCustomBackground(System.nanoTime())
                withContext(Dispatchers.Main) {
                    customVersion++
                    if (!saved) Toast.makeText(context, "Could not use that photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.cosmeticEvents.collect { event ->
            when (event) {
                is CosmeticActionResult.Claimed -> claimedItem = pendingItem
                is CosmeticActionResult.Purchased -> {
                    val item = pendingItem
                    val message = when {
                        item == null -> null
                        event.usedFreePick -> "${item.name} is yours. Free pick used."
                        else -> "${item.name} is yours for ${event.pricePaid} points."
                    }
                    if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
                is CosmeticActionResult.NotEnoughPoints ->
                    Toast.makeText(context, "You need ${event.shortfall} more points.", Toast.LENGTH_SHORT).show()
                is CosmeticActionResult.Locked ->
                    Toast.makeText(context, "Earn this streak medal first.", Toast.LENGTH_SHORT).show()
                is CosmeticActionResult.Failed ->
                    Toast.makeText(context, "Could not save. Try again.", Toast.LENGTH_SHORT).show()
                is CosmeticActionResult.Equipped -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { HuniScreenTitle(stringResource(R.string.cosmetics)) },
                navigationIcon = {
                    IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CosmeticsHeader(
                avatarId = avatarId,
                cosmetics = cosmetics,
                rewards = rewards,
                onClaimFree = { navController.navigate("settings/free_picks") },
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                categories.forEach { entry ->
                    FilterChip(
                        selected = category == entry,
                        onClick = { category = entry },
                        label = { Text(entry.title) },
                    )
                }
            }
            if (category == CosmeticCategory.BACKGROUND) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    ) { Text(if (backgroundStore.exists()) "Change photo" else "Pick a photo") }
                    if (backgroundStore.exists()) {
                        TextButton(onClick = {
                            scope.launch(Dispatchers.IO) {
                                backgroundStore.remove()
                                if (CustomBackground.isCustomId(cosmetics.equippedBackground)) {
                                    viewModel.unequipCosmetic(CosmeticCategory.BACKGROUND)
                                }
                                withContext(Dispatchers.Main) { customVersion++ }
                            }
                        }) { Text("Remove photo") }
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (category != CosmeticCategory.STREAK_FRAME) {
                    item(key = "none") {
                        NoneCard(
                            category = category,
                            equipped = cosmetics.isCategoryEquipped(category),
                            onClick = {
                                pendingItem = null
                                viewModel.unequipCosmetic(category)
                            },
                        )
                    }
                }
                if (category == CosmeticCategory.BACKGROUND) {
                    item(key = "custom") {
                        val hasCustom = remember(customVersion, backgroundStore.exists()) { backgroundStore.exists() }
                        CustomBackgroundCard(
                            equipped = hasCustom && CustomBackground.isCustomId(cosmetics.equippedBackground),
                            hasPhoto = hasCustom,
                            customKey = customVersion,
                            onClick = {
                                if (hasCustom) {
                                    val id = CustomBackground.nextId(cosmetics.equippedBackground)
                                    viewModel.equipCustomBackground(CustomBackground.revision(id))
                                } else {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            },
                        )
                    }
                }
                items(CosmeticCatalog.items(category), key = { it.id }) { item ->
                    CosmeticCard(
                        item = item,
                        avatarId = avatarId,
                        cosmetics = cosmetics,
                        rewards = rewards,
                        onClick = {
                            if (item.id in cosmetics.ownedIds) {
                                if (cosmetics.equippedId(item.category) == item.id && item.category != CosmeticCategory.GLASSES) {
                                    viewModel.unequipCosmetic(item.category)
                                } else {
                                    viewModel.equipCosmetic(item.id)
                                }
                            } else if (item.isStreakReward) {
                                if (item.trophyId != null && item.trophyId in rewards.unlockedTrophies) {
                                    pendingItem = item
                                    viewModel.buyOrClaimCosmetic(item.id)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Earn the ${item.streakDays}-day streak medal first.",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            } else {
                                confirmItem = item
                            }
                        },
                    )
                }
            }
        }
    }

    confirmItem?.let { item ->
        val freeAvailable = item.category.hasFreePick && item.category !in cosmetics.freePicksUsed
        val shortfall = (item.price - rewards.points).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { confirmItem = null },
            title = { Text("Get ${item.name}?") },
            text = {
                Text(
                    when {
                        freeAvailable -> "Use your free ${item.category.title.lowercase()} pick for this item."
                        shortfall > 0 -> "This costs ${item.price} points. You have ${rewards.points} points and need $shortfall more."
                        else -> "This costs ${item.price} points. You have ${rewards.points} points."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = freeAvailable || shortfall == 0,
                    onClick = {
                        confirmItem = null
                        pendingItem = item
                        viewModel.buyOrClaimCosmetic(item.id)
                    },
                ) {
                    Text(if (freeAvailable) "Use free pick" else "Get for ${item.price}")
                }
            },
            dismissButton = { TextButton(onClick = { confirmItem = null }) { Text("Cancel") } },
        )
    }

    claimedItem?.let { item ->
        StreakFrameClaimOverlay(item = item, onDismiss = { claimedItem = null })
    }

    if (showFreePicker) {
        FreePicksPopup(
            categories = CosmeticCatalog.unusedFreePickCategories(cosmetics.freePicksUsed),
            onClaim = { chosen ->
                category = chosen
                showFreePicker = false
            },
            onLater = { showFreePicker = false },
        )
    }
}

private fun CosmeticsSnapshot.equippedId(category: CosmeticCategory): String? = when (category) {
    CosmeticCategory.HAT -> equippedHat
    CosmeticCategory.GLASSES -> equippedGlasses
    CosmeticCategory.FRAME, CosmeticCategory.STREAK_FRAME -> equippedFrame
    CosmeticCategory.BACKGROUND -> equippedBackground
}

private fun CosmeticsSnapshot.isCategoryEquipped(category: CosmeticCategory): Boolean = equippedId(category) != null

@Composable
private fun CosmeticsHeader(
    avatarId: String,
    cosmetics: CosmeticsSnapshot,
    rewards: RewardsSnapshot,
    onClaimFree: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HuniAvatar(
            avatarId = avatarId,
            hatId = cosmetics.equippedHat,
            glassesId = cosmetics.equippedGlasses,
            frameId = cosmetics.equippedFrame,
            contentDescription = "Your look",
            modifier = Modifier.size(96.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${rewards.points} points",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            val freeLeft = CosmeticCatalog.unusedFreePickCategories(cosmetics.freePicksUsed)
            Text(
                text = if (freeLeft.isEmpty()) {
                    "Your free picks are used."
                } else {
                    "Free pick ready: ${freeLeft.joinToString(", ") { it.title.lowercase() }}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (freeLeft.isNotEmpty()) {
                TextButton(
                    onClick = onClaimFree,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp),
                ) {
                    Text("Claim free item")
                }
            }
        }
    }
}

@Composable
private fun CosmeticCard(
    item: CosmeticItem,
    avatarId: String,
    cosmetics: CosmeticsSnapshot,
    rewards: RewardsSnapshot,
    onClick: () -> Unit,
) {
    val owned = item.id in cosmetics.ownedIds
    val equipped = when (item.category) {
        CosmeticCategory.HAT -> cosmetics.equippedHat == item.id
        CosmeticCategory.GLASSES -> cosmetics.equippedGlasses == item.id
        CosmeticCategory.FRAME, CosmeticCategory.STREAK_FRAME -> cosmetics.equippedFrame == item.id
        CosmeticCategory.BACKGROUND -> cosmetics.equippedBackground == item.id
    }
    val streakLocked = item.isStreakReward && (item.trophyId == null || item.trophyId !in rewards.unlockedTrophies)
    val freePick = !owned && !item.isStreakReward && item.category.hasFreePick && item.category !in cosmetics.freePicksUsed
    val status = when {
        equipped -> "Wearing"
        owned -> "Owned"
        item.isStreakReward && streakLocked -> "${item.streakDays}-day medal"
        item.isStreakReward -> "Claim"
        freePick -> "Free pick"
        else -> "${item.price} pts"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = if (equipped) 2.dp else 1.dp,
                    color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(18.dp),
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight)
                when (item.category) {
                    CosmeticCategory.HAT -> HuniAvatar(avatarId, Modifier.size(side), hatId = item.id, contentDescription = item.name)
                    CosmeticCategory.GLASSES -> HuniAvatar(avatarId, Modifier.size(side), glassesId = item.id, contentDescription = item.name)
                    CosmeticCategory.FRAME, CosmeticCategory.STREAK_FRAME ->
                        HuniAvatar(avatarId, Modifier.size(side), frameId = item.id, contentDescription = item.name)
                    CosmeticCategory.BACKGROUND -> HuniBackground(item.id, Modifier.fillMaxSize())
                }
            }
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun NoneCard(category: CosmeticCategory, equipped: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = if (equipped) 2.dp else 1.dp,
                    color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.close),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
        Text("None", style = MaterialTheme.typography.labelMedium)
        Text(
            text = if (equipped) "Wearing" else "Free",
            style = MaterialTheme.typography.labelSmall,
            color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CustomBackgroundCard(
    equipped: Boolean,
    hasPhoto: Boolean,
    customKey: Int,
    onClick: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember(context) { BackgroundStore(context.filesDir) }
    val id = remember(customKey, hasPhoto) { CustomBackground.id(customKey.toLong()) }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = if (equipped) 2.dp else 1.dp,
                    color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (hasPhoto && store.exists()) {
                HuniBackground(backgroundId = id, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            } else {
                Icon(
                    painter = painterResource(R.drawable.hide_image),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Text("Your photo", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = when {
                equipped -> "Wearing"
                hasPhoto -> "Free"
                else -> "Pick"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class ClaimParticle(
    val angle: Float,
    val speed: Float,
    val color: Color,
    val width: Float,
    val height: Float,
    val spin: Float,
)

private val ClaimConfettiColors = listOf(
    Color(0xFFFF8A3D),
    Color(0xFFFFD166),
    Color(0xFFFFF4E6),
    Color(0xFFB79CFF),
    Color(0xFFFFA8C5),
    Color(0xFF7CE0C3),
)

/** Small confetti popup shown when a streak frame is claimed. Respects reduced motion. */
@Composable
private fun StreakFrameClaimOverlay(item: CosmeticItem, onDismiss: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = rememberSystemAnimationsEnabled()
    val frameScale = remember { Animatable(if (animationsEnabled) 0.6f else 1f) }
    val glowAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val textAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val confetti = remember { Animatable(0f) }

    BackHandler(onBack = onDismiss)
    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        if (animationsEnabled) {
            glowAlpha.animateTo(1f, tween(240))
            frameScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
            kotlinx.coroutines.delay(260)
            confetti.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            kotlinx.coroutines.delay(180)
            textAlpha.animateTo(1f, tween(280))
        }
    }

    val particles = remember {
        val random = Random(item.id.hashCode())
        List(38) {
            val angle = (-150f + random.nextFloat() * 120f) * (Math.PI.toFloat() / 180f)
            ClaimParticle(
                angle = angle,
                speed = 0.35f + random.nextFloat() * 0.75f,
                color = ClaimConfettiColors[it % ClaimConfettiColors.size],
                width = 6f + random.nextFloat() * 6f,
                height = 10f + random.nextFloat() * 8f,
                spin = -540f + random.nextFloat() * 1080f,
            )
        }
    }
    val drawable = item.drawableRes ?: return

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val frameSize: Dp = minOf(maxWidth * 0.5f, maxHeight * 0.4f).coerceAtLeast(140.dp)
        if (animationsEnabled) {
            Canvas(Modifier.fillMaxSize()) {
                val t = confetti.value
                if (t <= 0f || t >= 1f) return@Canvas
                val origin = Offset(size.width / 2f, size.height * 0.40f)
                val unit = size.minDimension
                particles.forEach { particle ->
                    val distance = particle.speed * unit * t
                    val x = origin.x + cos(particle.angle) * distance
                    val y = origin.y + sin(particle.angle) * distance + unit * 0.55f * t * t
                    val alpha = (1f - t * t).coerceIn(0f, 1f)
                    rotate(degrees = particle.spin * t, pivot = Offset(x, y)) {
                        drawRoundRect(
                            color = particle.color.copy(alpha = alpha),
                            topLeft = Offset(x - particle.width / 2f, y - particle.height / 2f),
                            size = Size(particle.width, particle.height),
                            cornerRadius = CornerRadius(2f, 2f),
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 28.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(frameSize), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFFFFB45C).copy(alpha = 0.30f * glowAlpha.value),
                        radius = size.minDimension * 0.5f,
                    )
                }
                Image(
                    painter = painterResource(drawable),
                    contentDescription = null,
                    modifier = Modifier
                        .size(frameSize)
                        .graphicsLayer {
                            scaleX = frameScale.value
                            scaleY = frameScale.value
                        },
                )
            }
            Column(
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Streak frame claimed",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFFF4EA),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${item.name} · ${item.streakDays}-day streak",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.clip(CircleShape).background(Color(0xFFFF8A3D)),
                ) {
                    Text("Wear it", color = Color(0xFF1B1208), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
