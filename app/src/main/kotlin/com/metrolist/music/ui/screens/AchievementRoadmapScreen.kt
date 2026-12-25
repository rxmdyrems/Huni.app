/**
 * Achievement Roadmap: a native, vertically winding path from the first listen to a 365-day streak.
 * Medals sit on the left and milestone cards on the right. Recent Rewards lives in a bottom panel
 * that shows four entries by default and expands to the full local history.
 */
package com.metrolist.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalOptionalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.MiniPlayerBottomSpacing
import com.metrolist.music.constants.MiniPlayerHeight
import com.metrolist.music.ui.component.AchievementCelebrationOverlay
import com.metrolist.music.ui.component.BottomSheet
import com.metrolist.music.ui.component.collapsedAnchor
import com.metrolist.music.ui.component.rememberBottomSheetState
import com.metrolist.music.ui.component.HuniExpression
import com.metrolist.music.ui.component.HuniMascot
import com.metrolist.music.ui.component.HuniModalCard
import com.metrolist.music.ui.component.HuniModalDialog
import com.metrolist.music.ui.component.HuniPrimaryButton
import com.metrolist.music.ui.component.LocalHuniModalMaxHeight
import com.metrolist.music.utils.HuniTrophies
import com.metrolist.music.utils.RECENT_REWARDS_PREVIEW_COUNT
import com.metrolist.music.utils.RewardCategory
import com.metrolist.music.utils.RewardHistoryEntry
import com.metrolist.music.utils.RewardsSnapshot
import com.metrolist.music.utils.RoadmapMilestoneState
import com.metrolist.music.utils.TrophyDefinition
import com.metrolist.music.utils.nextRewardTrophy
import com.metrolist.music.utils.recentRewardsForDisplay
import com.metrolist.music.utils.rewardTrophyBonus
import com.metrolist.music.utils.rewardTrophyProgress
import com.metrolist.music.utils.roadmapInitialIndex
import com.metrolist.music.utils.roadmapMilestoneState
import com.metrolist.music.viewmodels.RewardsViewModel
import java.text.DateFormat
import java.util.Date
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AchievementRoadmapScreen(
    navController: NavController,
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val rewards by viewModel.snapshot.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val medalCenters = remember { mutableStateMapOf<Int, Offset>() }
    var selectedTrophy by remember { mutableStateOf<TrophyDefinition?>(null) }
    var previewTrophy by remember { mutableStateOf<TrophyDefinition?>(null) }
    var didInitialScroll by rememberSaveable { mutableStateOf(false) }
    var collapsedSheetHeightPx by remember { mutableIntStateOf(0) }
    var showPreviewPicker by remember { mutableStateOf(false) }
    val nextTrophy = nextRewardTrophy(rewards)
    val nextIndex = roadmapInitialIndex(rewards)
    val allComplete = rewards.isLoaded && HuniTrophies.all.all { it.id in rewards.unlockedTrophies }
    val systemInsets = WindowInsets.systemBars.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val collapsedSheetHeight = with(density) { collapsedSheetHeightPx.toDp() }
    val playerConnection = LocalOptionalPlayerConnection.current
    val currentMedia = if (playerConnection != null) {
        playerConnection.mediaMetadata.collectAsStateWithLifecycle().value
    } else {
        null
    }
    val miniPlayerOffset = if (currentMedia != null) MiniPlayerBottomSpacing + MiniPlayerHeight else 0.dp
    val sheetContentBottomPadding = systemInsets.calculateBottomPadding() + miniPlayerOffset

    // Position the roadmap around the current or next milestone once, when the layout is ready.
    LaunchedEffect(rewards.isLoaded, didInitialScroll, nextIndex, medalCenters.size, scrollState.maxValue) {
        if (!rewards.isLoaded || didInitialScroll) return@LaunchedEffect
        if (medalCenters.size < HuniTrophies.all.size || scrollState.maxValue <= 0) return@LaunchedEffect
        if (nextIndex != null) {
            val center = medalCenters[nextIndex] ?: return@LaunchedEffect
            val target = (center.y - scrollState.viewportSize * 0.28f).roundToInt().coerceIn(0, scrollState.maxValue)
            scrollState.scrollTo(target)
        } else {
            scrollState.scrollTo(scrollState.maxValue)
        }
        didInitialScroll = true
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                    ),
                ),
            ),
    ) {
        // Measure the collapsed content so the sheet fits 0, 1, 2 or more rows and large text.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0f)
                .clearAndSetSemantics {}
                .onSizeChanged { collapsedSheetHeightPx = it.height },
        ) {
            RecentRewardsCollapsedContent(
                history = rewards.recentHistory,
                bottomPadding = sheetContentBottomPadding,
                interactive = false,
                onHeaderClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    top = systemInsets.calculateTopPadding(),
                    bottom = collapsedSheetHeight + 24.dp,
                    start = systemInsets.calculateStartPadding(layoutDirection) + 16.dp,
                    end = systemInsets.calculateEndPadding(layoutDirection) + 16.dp,
                ),
        ) {
            RoadmapTopBar(onBack = { navController.popBackStack() })
            Spacer(Modifier.height(4.dp))
            RoadmapSummary(
                rewards = rewards,
                nextTrophy = nextTrophy,
                onPointsClick = { navController.navigate("rewards") },
            )
            Spacer(Modifier.height(14.dp))
            RoadmapPath(
                rewards = rewards,
                nextIndex = nextIndex,
                medalCenters = medalCenters,
                onMedalPositioned = { index, center -> medalCenters[index] = center },
                onMedalClick = { selectedTrophy = it },
            )
            if (allComplete) {
                Spacer(Modifier.height(8.dp))
                RoadmapCompleteCard()
            }
            if (BuildConfig.DEBUG) {
                TextButton(
                    onClick = { showPreviewPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.reward_preview_celebration))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        val history = rewards.recentHistory
        val canExpand = history.size > RECENT_REWARDS_PREVIEW_COUNT
        val sheetState = rememberBottomSheetState(
            dismissedBound = collapsedSheetHeight,
            expandedBound = maxHeight,
            collapsedBound = collapsedSheetHeight,
            initialAnchor = collapsedAnchor,
        )
        val rewardsListState = rememberLazyListState()
        val sheetNestedScrollConnection = remember(sheetState) {
            sheetState.preUpPostDownNestedScrollConnection
        }
        val sheetColor = MaterialTheme.colorScheme.surfaceContainer
        BottomSheet(
            state = sheetState,
            modifier = Modifier.fillMaxSize(),
            isExpandable = canExpand,
            fadeContentWithProgress = false,
            collapsedContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(sheetColor),
                ) {
                    RecentRewardsCollapsedContent(
                        history = history,
                        bottomPadding = sheetContentBottomPadding,
                        interactive = canExpand,
                        onHeaderClick = { if (canExpand) sheetState.expandSoft() },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            },
        ) {
            RecentRewardsExpandedContent(
                history = history,
                bottomPadding = sheetContentBottomPadding,
                topInset = systemInsets.calculateTopPadding(),
                sheetProgress = { sheetState.progress },
                onCollapse = { sheetState.collapseSoft() },
                listState = rewardsListState,
                nestedScrollConnection = sheetNestedScrollConnection,
                modifier = Modifier.fillMaxSize(),
            )
        }

        selectedTrophy?.let { trophy ->
            MedalDetailsDialog(
                trophy = trophy,
                rewards = rewards,
                onDismiss = { selectedTrophy = null },
            )
        }
        previewTrophy?.let { trophy ->
            AchievementCelebrationOverlay(
                trophy = trophy,
                onDismiss = { previewTrophy = null },
            )
        }
        if (BuildConfig.DEBUG && showPreviewPicker) {
            DebugMedalPreviewDialog(
                onDismiss = { showPreviewPicker = false },
                onPreview = { previewTrophy = it },
            )
        }
    }
}

@Composable
private fun RoadmapTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBack,
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.achievement_roadmap),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.achievement_roadmap_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        HuniMascot(expression = HuniExpression.HAPPY, size = 56.dp)
    }
}

@Composable
private fun RoadmapSummary(
    rewards: RewardsSnapshot,
    nextTrophy: TrophyDefinition?,
    onPointsClick: () -> Unit,
) {
    val total = HuniTrophies.all.size
    val unlockedCount = HuniTrophies.all.count { it.id in rewards.unlockedTrophies }
    val nextProgressText = nextTrophy?.let { trophy ->
        when {
            trophy.streakDays != null -> stringResource(
                R.string.reward_trophy_progress,
                rewards.currentStreak.coerceAtMost(trophy.streakDays),
                trophy.streakDays,
            )
            else -> stringResource(R.string.roadmap_first_listen_progress)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = onPointsClick,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_star),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.roadmap_points_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = stringResource(R.string.roadmap_points_value, rewards.points),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.arrow_forward),
                            contentDescription = stringResource(R.string.reward_open_roadmap),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reward_current_streak),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.reward_days, rewards.currentStreak, rewards.currentStreak),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else unlockedCount.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.achievement_roadmap_progress, unlockedCount, total),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (nextProgressText != null) {
                    Text(
                        text = stringResource(R.string.roadmap_next_progress, nextProgressText),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoadmapPath(
    rewards: RewardsSnapshot,
    nextIndex: Int?,
    medalCenters: Map<Int, Offset>,
    onMedalPositioned: (Int, Offset) -> Unit,
    onMedalClick: (TrophyDefinition) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    var canvasOrigin by remember { mutableStateOf(Offset.Unspecified) }

    Box(Modifier.fillMaxWidth()) {
        // The winding path is drawn behind the milestones from the measured medal centers.
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .onGloballyPositioned { canvasOrigin = it.positionInRoot() },
        ) {
            if (canvasOrigin == Offset.Unspecified) return@Canvas
            val ordered = HuniTrophies.all.indices.mapNotNull { index ->
                medalCenters[index]?.let { it - canvasOrigin }
            }
            if (ordered.size < 2) return@Canvas

            fun buildPath(points: List<Offset>): Path {
                val path = Path()
                if (points.isEmpty()) return path
                path.moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val previous = points[i - 1]
                    val current = points[i]
                    val midY = (previous.y + current.y) / 2f
                    path.cubicTo(previous.x, midY, current.x, midY, current.x, current.y)
                }
                return path
            }

            val gap = 48.dp.toPx()
            val extended = listOf(Offset(ordered.first().x, ordered.first().y - gap)) +
                ordered +
                listOf(Offset(ordered.last().x, ordered.last().y + gap * 0.6f))
            val trackWidth = 26.dp.toPx()
            val lineWidth = 8.dp.toPx()
            drawPath(
                path = buildPath(extended),
                color = primary.copy(alpha = 0.18f),
                style = Stroke(width = trackWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val completedCount = if (nextIndex == null) ordered.size else (nextIndex + 1).coerceIn(1, ordered.size)
            val completedPoints = extended.take(1 + completedCount)
            if (completedPoints.size >= 2) {
                drawPath(
                    path = buildPath(completedPoints),
                    color = primary,
                    style = Stroke(width = lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            if (completedCount < ordered.size) {
                val futurePoints = listOf(ordered[completedCount - 1]) +
                    ordered.drop(completedCount) +
                    listOf(extended.last())
                drawPath(
                    path = buildPath(futurePoints),
                    color = primary.copy(alpha = 0.38f),
                    style = Stroke(
                        width = lineWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 12.dp.toPx())),
                    ),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HuniTrophies.all.forEachIndexed { index, trophy ->
                val state = roadmapMilestoneState(rewards, trophy)
                RoadmapMilestoneRow(
                    index = index,
                    trophy = trophy,
                    state = state,
                    rewards = rewards,
                    onClick = { onMedalClick(trophy) },
                    onMedalPositioned = { coordinates ->
                        val center = coordinates.positionInRoot() +
                            Offset(coordinates.size.width / 2f, coordinates.size.height / 2f)
                        onMedalPositioned(index, center)
                    },
                )
            }
        }
    }
}

@Composable
private fun RoadmapMilestoneRow(
    index: Int,
    trophy: TrophyDefinition,
    state: RoadmapMilestoneState,
    rewards: RewardsSnapshot,
    onClick: () -> Unit,
    onMedalPositioned: (LayoutCoordinates) -> Unit,
) {
    val viewMedalLabel = stringResource(R.string.roadmap_view_medal)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClickLabel = viewMedalLabel, role = Role.Button, onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (index % 2 == 1) {
            Spacer(Modifier.width(22.dp))
        }
        Column(
            modifier = Modifier.widthIn(min = 92.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (state == RoadmapMilestoneState.CURRENT) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = stringResource(R.string.roadmap_current),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            MedalVisual(
                trophy = trophy,
                state = state,
                size = 84.dp,
                modifier = Modifier.onGloballyPositioned(onMedalPositioned),
            )
        }
        MilestoneCard(
            trophy = trophy,
            state = state,
            rewards = rewards,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MedalVisual(
    trophy: TrophyDefinition,
    state: RoadmapMilestoneState,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val locked = state == RoadmapMilestoneState.LOCKED
    val current = state == RoadmapMilestoneState.CURRENT
    val grayscale = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

    Box(modifier = modifier.size(size + 8.dp), contentAlignment = Alignment.Center) {
        if (!locked) {
            Canvas(Modifier.matchParentSize()) {
                val radius = this.size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = if (current) 0.30f else 0.16f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
                if (!current) {
                    val rayColor = primary.copy(alpha = 0.55f)
                    repeat(8) { index ->
                        val angle = Math.toRadians((index * 45 + 20).toDouble())
                        val dx = cos(angle).toFloat()
                        val dy = sin(angle).toFloat()
                        drawLine(
                            color = rayColor,
                            start = Offset(center.x + dx * radius * 0.72f, center.y + dy * radius * 0.72f),
                            end = Offset(center.x + dx * radius * 0.93f, center.y + dy * radius * 0.93f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
        if (current) {
            Box(Modifier.size(size + 4.dp).clip(CircleShape).border(3.dp, primary, CircleShape))
        }
        Image(
            painter = painterResource(trophy.drawableRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(size).then(if (locked) Modifier.alpha(0.8f) else Modifier),
            colorFilter = if (locked) grayscale else null,
        )
        if (locked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF342548))
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.lock),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else if (!current) {
            Icon(
                painter = painterResource(R.drawable.ic_star),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.align(Alignment.TopEnd).size(22.dp),
            )
        }
    }
}

@Composable
private fun MilestoneCard(
    trophy: TrophyDefinition,
    state: RoadmapMilestoneState,
    rewards: RewardsSnapshot,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val borderColor = when (state) {
        RoadmapMilestoneState.CURRENT -> primary.copy(alpha = 0.85f)
        RoadmapMilestoneState.UNLOCKED -> primary.copy(alpha = 0.35f)
        RoadmapMilestoneState.LOCKED -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (state == RoadmapMilestoneState.CURRENT) 2.dp else 1.dp, borderColor),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(trophy.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(trophy.requirementRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state) {
                RoadmapMilestoneState.CURRENT -> {
                    StatusPill(
                        state = state,
                        text = stringResource(R.string.roadmap_in_progress),
                    )
                    trophy.streakDays?.let { target ->
                        val done = rewards.currentStreak.coerceAtMost(target)
                        LinearProgressIndicator(
                            progress = { rewardTrophyProgress(rewards, trophy) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.reward_trophy_progress, done, target),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } ?: Text(
                        text = stringResource(R.string.roadmap_first_listen_progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                RoadmapMilestoneState.UNLOCKED -> StatusPill(
                    state = state,
                    text = stringResource(R.string.reward_unlocked),
                )
                RoadmapMilestoneState.LOCKED -> StatusPill(
                    state = state,
                    text = stringResource(R.string.reward_locked),
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    state: RoadmapMilestoneState,
    text: String,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.35f
    val background: Color
    val foreground: Color
    val iconRes: Int?
    when (state) {
        RoadmapMilestoneState.UNLOCKED -> {
            background = if (dark) Color(0xFF204A2C) else Color(0xFFDDF3E3)
            foreground = if (dark) Color(0xFFB7EFC5) else Color(0xFF1F6B35)
            iconRes = R.drawable.check
        }
        RoadmapMilestoneState.CURRENT -> {
            background = MaterialTheme.colorScheme.primaryContainer
            foreground = MaterialTheme.colorScheme.onPrimaryContainer
            iconRes = null
        }
        RoadmapMilestoneState.LOCKED -> {
            background = MaterialTheme.colorScheme.surfaceVariant
            foreground = MaterialTheme.colorScheme.onSurfaceVariant
            iconRes = R.drawable.lock
        }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = background,
        contentColor = foreground,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(13.dp),
                )
            } else {
                Box(Modifier.size(8.dp).clip(CircleShape).background(foreground))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = foreground,
            )
        }
    }
}

@Composable
private fun RoadmapCompleteCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_star),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.roadmap_all_complete_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.roadmap_all_complete_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RecentRewardsHeader(
    expanded: Boolean,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionLabel = stringResource(
        if (expanded) R.string.roadmap_collapse_rewards else R.string.roadmap_expand_rewards,
    )
    val headerModifier = if (interactive) {
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = actionLabel, onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Column(headerModifier.padding(top = 10.dp, bottom = 4.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.reward_recent_activity),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun RecentRewardsCollapsedContent(
    history: List<RewardHistoryEntry>,
    bottomPadding: Dp,
    interactive: Boolean,
    onHeaderClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = recentRewardsForDisplay(history, expanded = false)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding),
    ) {
        RecentRewardsHeader(
            expanded = false,
            interactive = interactive,
            onClick = onHeaderClick,
        )
        if (visible.isEmpty()) {
            Text(
                text = stringResource(R.string.reward_no_activity_short),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                visible.forEach { entry -> HistoryRow(entry) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RecentRewardsExpandedContent(
    history: List<RewardHistoryEntry>,
    bottomPadding: Dp,
    topInset: Dp,
    sheetProgress: () -> Float,
    onCollapse: () -> Unit,
    listState: LazyListState,
    nestedScrollConnection: NestedScrollConnection,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxSize()) {
            SheetTopInsetSpacer(topInset = topInset, progress = sheetProgress)
            RecentRewardsHeader(
                expanded = true,
                interactive = true,
                onClick = onCollapse,
            )
            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.reward_no_activity_short),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .nestedScroll(nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        bottom = bottomPadding + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(history, key = { it.eventKey }) { entry -> HistoryRow(entry) }
                }
            }
        }
    }
}

@Composable
private fun SheetTopInsetSpacer(
    topInset: Dp,
    progress: () -> Float,
) {
    val topInsetPx = with(LocalDensity.current) { topInset.roundToPx() }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val height = (topInsetPx * progress().coerceIn(0f, 1f)).roundToInt()
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(placeable.width, height) { placeable.place(0, 0) }
            },
    )
}

@Composable
private fun HistoryRow(entry: RewardHistoryEntry) {
    val titleRes: Int
    val iconRes: Int
    when (entry.category) {
        RewardCategory.LISTENING -> {
            titleRes = R.string.reward_title_listening
            iconRes = R.drawable.music_note
        }
        RewardCategory.DOWNLOAD -> {
            titleRes = R.string.reward_title_download
            iconRes = R.drawable.download
        }
        RewardCategory.STREAK -> {
            titleRes = R.string.reward_title_streak
            iconRes = R.drawable.ic_star
        }
        RewardCategory.TROPHY -> {
            titleRes = R.string.reward_title_trophy
            iconRes = R.drawable.ic_trophy
        }
        RewardCategory.COSMETIC -> {
            titleRes = R.string.cosmetics
            iconRes = R.drawable.crown
        }
    }
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    val dateText = remember(entry.createdAtMillis) { dateFormat.format(Date(entry.createdAtMillis)) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (entry.category == RewardCategory.TROPHY || entry.category == RewardCategory.STREAK || entry.category == RewardCategory.COSMETIC) {
                    Color.Unspecified
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${entry.label} · $dateText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (entry.points > 0) {
            Text(
                text = stringResource(R.string.reward_earned_points, entry.points),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * Medal details modal: centered floating card with a 120 dp medal, name, requirement,
 * status, current progress, bonus points and an orange "Done" text button.
 */
@Composable
fun MedalDetailsDialog(
    trophy: TrophyDefinition,
    rewards: RewardsSnapshot,
    onDismiss: () -> Unit,
) {
    val state = roadmapMilestoneState(rewards, trophy)
    val unlocked = state == RoadmapMilestoneState.UNLOCKED
    val bonus = rewardTrophyBonus(trophy)
    val statusText = stringResource(
        when (state) {
            RoadmapMilestoneState.UNLOCKED -> R.string.reward_unlocked
            RoadmapMilestoneState.CURRENT -> R.string.roadmap_in_progress
            RoadmapMilestoneState.LOCKED -> R.string.reward_locked
        },
    )
    val progressText = when {
        trophy.id == "first_listen" -> if (unlocked) {
            stringResource(R.string.reward_medal_completed)
        } else {
            stringResource(R.string.roadmap_first_listen_progress)
        }
        trophy.streakDays != null -> {
            val target = trophy.streakDays
            stringResource(
                R.string.reward_medal_progress_days,
                rewards.currentStreak.coerceAtMost(target),
                target,
            )
        }
        else -> stringResource(R.string.reward_medal_not_started)
    }
    val remainingText = if (!unlocked) {
        trophy.streakDays?.let { target ->
            val remaining = (target - rewards.currentStreak).coerceAtLeast(0)
            pluralStringResource(R.plurals.reward_days_remaining, remaining, remaining)
        }
    } else {
        null
    }

    HuniModalDialog(onDismissRequest = onDismiss) {
        HuniModalCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = LocalHuniModalMaxHeight.current)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MedalVisual(
                    trophy = trophy,
                    state = state,
                    size = 120.dp,
                    contentDescription = stringResource(trophy.titleRes),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(trophy.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                StatusPill(state = state, text = statusText)
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(trophy.requirementRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.reward_medal_status, statusText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(R.string.reward_medal_progress_value, progressText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                    if (remainingText != null) {
                        Text(
                            text = remainingText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (bonus > 0) {
                        Text(
                            text = stringResource(R.string.reward_medal_bonus_value, bonus),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.reward_medal_no_bonus),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Text(
                            text = stringResource(R.string.reward_medal_done),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shows the roadmap welcome once on the first launch after the v0.9.32 upgrade.
 * The acknowledgment is persisted locally, so the message never repeats.
 */
@Composable
fun RoadmapIntroHost(
    navController: NavController,
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val rewards by viewModel.snapshot.collectAsStateWithLifecycle()
    if (rewards.isLoaded && !rewards.roadmapIntroSeen) {
        RoadmapIntroDialog(
            onDismiss = { viewModel.acknowledgeRoadmapIntro() },
            onOpenRoadmap = {
                viewModel.acknowledgeRoadmapIntro()
                navController.navigate("rewards/roadmap")
            },
        )
    }
}

/**
 * One-time welcome message for the roadmap after the v0.9.32 upgrade.
 * The caller persists the acknowledgment on dismiss or open.
 */
@Composable
fun RoadmapIntroDialog(
    onDismiss: () -> Unit,
    onOpenRoadmap: () -> Unit,
) {
    HuniModalDialog(onDismissRequest = onDismiss) {
        HuniModalCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = LocalHuniModalMaxHeight.current)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HuniMascot(expression = HuniExpression.HAPPY, size = 88.dp)
                Text(
                    text = stringResource(R.string.roadmap_intro_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.roadmap_intro_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                HuniPrimaryButton(
                    text = stringResource(R.string.roadmap_intro_open),
                    onClick = onOpenRoadmap,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.roadmap_intro_dismiss),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/**
 * Debug-only medal picker. It previews any celebration without changing stored rewards,
 * acknowledgments, points, streaks or history.
 */
@Composable
fun DebugMedalPreviewDialog(
    onDismiss: () -> Unit,
    onPreview: (TrophyDefinition) -> Unit,
) {
    HuniModalDialog(onDismissRequest = onDismiss) {
        HuniModalCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = LocalHuniModalMaxHeight.current)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.reward_debug_preview_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                HuniTrophies.all.forEach { trophy ->
                    Surface(
                        onClick = {
                            onPreview(trophy)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(trophy.drawableRes),
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = stringResource(trophy.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.reward_medal_done))
                }
            }
        }
    }
}
