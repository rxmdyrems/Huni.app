package com.metrolist.music.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.AchievementCelebrationOverlay
import com.metrolist.music.ui.component.HuniSectionHeader
import com.metrolist.music.utils.HuniTrophies
import com.metrolist.music.utils.RewardCategory
import com.metrolist.music.utils.RewardHistoryEntry
import com.metrolist.music.utils.RewardsSnapshot
import com.metrolist.music.utils.TrophyDefinition
import com.metrolist.music.utils.nextRewardTrophy
import com.metrolist.music.utils.rewardTrophyProgress
import com.metrolist.music.viewmodels.RewardsViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun TrophiesRewardsScreen(
    navController: NavController,
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val rewards by viewModel.snapshot.collectAsStateWithLifecycle()
    val contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val nextTrophy = nextRewardTrophy(rewards)
    val progress = nextTrophy?.let { rewardTrophyProgress(rewards, it) } ?: 1f
    var selectedTrophy by remember { mutableStateOf<TrophyDefinition?>(null) }
    var previewTrophy by remember { mutableStateOf<TrophyDefinition?>(null) }
    var showPreviewPicker by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.reward_points_title),
                fontWeight = FontWeight.Bold,
            )
        },
        navigationIcon = {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 8.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "rewards_overview") {
            RewardsOverview(rewards)
        }
        item(key = "rewards_roadmap") {
            RoadmapEntryCard(rewards) { navController.navigate("rewards/roadmap") }
        }
        item(key = "rewards_next_trophy") {
            NextTrophyCard(nextTrophy, progress, rewards)
        }
        item(key = "rewards_breakdown") {
            PointsBreakdown(rewards)
        }
        item(key = "rewards_trophy_heading") {
            HuniSectionHeader(text = stringResource(R.string.reward_all_trophies))
        }
        items(HuniTrophies.all, key = { "trophy_${it.id}" }) { trophy ->
            TrophyRow(
                trophy = trophy,
                unlocked = trophy.id in rewards.unlockedTrophies,
                onClick = { selectedTrophy = trophy },
            )
        }
        item(key = "rewards_history_heading") {
            HuniSectionHeader(text = stringResource(R.string.reward_recent_activity))
        }
        if (rewards.recentHistory.isEmpty()) {
            item(key = "rewards_history_empty") {
                Text(
                    text = stringResource(R.string.reward_no_activity),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            }
        } else {
            items(rewards.recentHistory, key = { "reward_${it.eventKey}" }) { entry ->
                HistoryRow(entry)
            }
        }
        item(key = "rewards_value_note") {
            Text(
                text = stringResource(R.string.reward_points_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        if (BuildConfig.DEBUG) {
            item(key = "rewards_debug_preview") {
                TextButton(onClick = { showPreviewPicker = true }) {
                    Text(stringResource(R.string.reward_preview_celebration))
                }
            }
        }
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
private fun RoadmapEntryCard(rewards: RewardsSnapshot, onClick: () -> Unit) {
    val unlockedCount = HuniTrophies.all.count { it.id in rewards.unlockedTrophies }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.achievement_roadmap),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.achievement_roadmap_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.achievement_roadmap_progress, unlockedCount, HuniTrophies.all.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = stringResource(R.string.reward_open_roadmap),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun RewardsOverview(rewards: RewardsSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = stringResource(R.string.reward_points_balance, rewards.points),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StreakStat(
                    title = stringResource(R.string.reward_current_streak),
                    value = pluralStringResource(R.plurals.reward_days, rewards.currentStreak, rewards.currentStreak),
                    modifier = Modifier.weight(1f),
                )
                StreakStat(
                    title = stringResource(R.string.reward_best_streak),
                    value = pluralStringResource(R.plurals.reward_days, rewards.bestStreak, rewards.bestStreak),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StreakStat(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NextTrophyCard(trophy: TrophyDefinition?, progress: Float, rewards: RewardsSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val shownTrophy = trophy ?: HuniTrophies.all.last()
            Image(
                painter = painterResource(shownTrophy.drawableRes),
                contentDescription = stringResource(shownTrophy.titleRes),
                modifier = Modifier.size(64.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.reward_next_trophy), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(stringResource(shownTrophy.titleRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = trophy?.let { stringResource(it.requirementRes) } ?: stringResource(R.string.reward_progress_complete),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                LinearProgressIndicator(
                    progress = progress.coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                )
                trophy?.streakDays?.let { target ->
                    Text(
                        stringResource(R.string.reward_trophy_progress, rewards.currentStreak.coerceAtMost(target), target),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun PointsBreakdown(rewards: RewardsSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PointsLine(stringResource(R.string.reward_points_from_listening), rewards.listeningPoints)
            PointsLine(stringResource(R.string.reward_points_from_downloads), rewards.downloadPoints)
            PointsLine(stringResource(R.string.reward_points_from_streaks), rewards.streakPoints)
        }
    }
}

@Composable
private fun PointsLine(label: String, points: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.reward_earned_points, points), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TrophyRow(trophy: TrophyDefinition, unlocked: Boolean, onClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (unlocked) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Image(
            painter = painterResource(trophy.drawableRes),
            contentDescription = stringResource(trophy.titleRes),
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
            alpha = if (unlocked) 1f else 0.5f,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(trophy.titleRes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(trophy.requirementRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = stringResource(if (unlocked) R.string.reward_unlocked else R.string.reward_locked),
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HistoryRow(entry: RewardHistoryEntry) {
    val categoryText = when (entry.category) {
        RewardCategory.LISTENING -> stringResource(R.string.reward_category_listening)
        RewardCategory.DOWNLOAD -> stringResource(R.string.reward_category_download)
        RewardCategory.STREAK -> stringResource(R.string.reward_category_streak)
        RewardCategory.TROPHY -> stringResource(R.string.reward_category_trophy)
        RewardCategory.COSMETIC -> stringResource(R.string.cosmetics)
    }
    val dateText = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.createdAtMillis))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(categoryText.take(1), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(entry.label, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            Text("$categoryText · $dateText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (entry.points > 0) {
            Text(stringResource(R.string.reward_earned_points, entry.points), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
