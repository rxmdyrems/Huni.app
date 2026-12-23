/**
 * Achievement Roadmap: the milestone path from the first listen to a 365-day streak.
 * Tapping a medal opens the medal details modal built on the shared Huni modal card.
 */
package com.metrolist.music.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.HuniModalCard
import com.metrolist.music.ui.component.HuniModalDialog
import com.metrolist.music.ui.component.LocalHuniModalMaxHeight
import com.metrolist.music.utils.HuniTrophies
import com.metrolist.music.utils.RewardsSnapshot
import com.metrolist.music.utils.TrophyDefinition
import com.metrolist.music.utils.rewardTrophyBonus
import com.metrolist.music.utils.rewardTrophyProgress
import com.metrolist.music.viewmodels.RewardsViewModel

@Composable
fun AchievementRoadmapScreen(
    navController: NavController,
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val rewards by viewModel.snapshot.collectAsStateWithLifecycle()
    val contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    var selectedTrophy by remember { mutableStateOf<TrophyDefinition?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                end = 20.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "roadmap_header") {
                RoadmapHeader(rewards)
            }
            itemsIndexed(HuniTrophies.all, key = { _, trophy -> "roadmap_${trophy.id}" }) { index, trophy ->
                RoadmapMilestone(
                    trophy = trophy,
                    rewards = rewards,
                    isLast = index == HuniTrophies.all.lastIndex,
                    onClick = { selectedTrophy = trophy },
                )
            }
        }

        selectedTrophy?.let { trophy ->
            MedalDetailsDialog(
                trophy = trophy,
                rewards = rewards,
                onDismiss = { selectedTrophy = null },
            )
        }
    }
}

@Composable
private fun RoadmapHeader(rewards: RewardsSnapshot) {
    val total = HuniTrophies.all.size
    val unlockedCount = HuniTrophies.all.count { it.id in rewards.unlockedTrophies }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.achievement_roadmap_tagline),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.achievement_roadmap_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else unlockedCount.toFloat() / total },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text(
                text = stringResource(R.string.achievement_roadmap_progress, unlockedCount, total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun RoadmapMilestone(
    trophy: TrophyDefinition,
    rewards: RewardsSnapshot,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val unlocked = trophy.id in rewards.unlockedTrophies
    val bonus = rewardTrophyBonus(trophy)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (unlocked) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceContainerLow,
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            modifier = Modifier.width(76.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(trophy.drawableRes),
                    contentDescription = stringResource(trophy.titleRes),
                    modifier = Modifier.size(68.dp),
                    colorFilter = if (unlocked) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                )
                if (!unlocked) {
                    Icon(
                        painter = painterResource(R.drawable.lock),
                        contentDescription = stringResource(R.string.reward_locked),
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f))
                            .padding(5.dp),
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(2.dp)
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(vertical = 4.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        unlocked -> stringResource(R.string.reward_unlocked)
                        trophy.streakDays != null -> {
                            val remaining = (trophy.streakDays - rewards.currentStreak).coerceAtLeast(0)
                            pluralStringResource(R.plurals.reward_days_remaining, remaining, remaining)
                        }
                        else -> stringResource(R.string.reward_medal_not_started)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal,
                )
                if (bonus > 0) {
                    Text(
                        text = stringResource(R.string.reward_earned_points, bonus),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Medal details modal: centered floating card with a 120 dp medal, name, requirement,
 * current progress, bonus points and an orange "Done" text button.
 */
@Composable
fun MedalDetailsDialog(
    trophy: TrophyDefinition,
    rewards: RewardsSnapshot,
    onDismiss: () -> Unit,
) {
    val unlocked = trophy.id in rewards.unlockedTrophies
    val bonus = rewardTrophyBonus(trophy)
    val progressText = when {
        trophy.id == "first_listen" -> if (unlocked) {
            stringResource(R.string.reward_medal_completed)
        } else {
            stringResource(R.string.reward_medal_not_started)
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
                Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(trophy.drawableRes),
                        contentDescription = stringResource(trophy.titleRes),
                        modifier = Modifier.size(120.dp),
                        colorFilter = if (unlocked) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                    )
                    if (!unlocked) {
                        Icon(
                            painter = painterResource(R.drawable.lock),
                            contentDescription = stringResource(R.string.reward_locked),
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f))
                                .padding(8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(trophy.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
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
                        text = stringResource(R.string.reward_medal_progress_value, progressText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(R.string.reward_medal_bonus_value, bonus),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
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
