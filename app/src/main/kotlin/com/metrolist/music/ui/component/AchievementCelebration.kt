/**
 * Full-screen achievement celebration: no card, no modal. A dimmed screen with a bouncing
 * medal, a one-time confetti burst, light rays, light text and an orange pill button.
 */
package com.metrolist.music.ui.component

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.R
import com.metrolist.music.utils.HuniTrophies
import com.metrolist.music.utils.RewardPolicy
import com.metrolist.music.utils.TrophyDefinition
import com.metrolist.music.utils.rewardTrophyBonus
import com.metrolist.music.viewmodels.RewardsViewModel
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val color: Color,
    val width: Float,
    val height: Float,
    val spin: Float,
)

private val ConfettiColors = listOf(
    Color(0xFFFF8A3D),
    Color(0xFFFFD166),
    Color(0xFFFFF4E6),
    Color(0xFFB79CFF),
    Color(0xFFFFA8C5),
    Color(0xFF7CE0C3),
)

/**
 * Hosts the celebration queue. Unlocks are shown one at a time in milestone order and
 * stay visible until the user dismisses them. Acknowledged unlocks are persisted and
 * never played again, including after rotation or app restart.
 */
@Composable
fun AchievementCelebrationHost(
    viewModel: RewardsViewModel = hiltViewModel(),
) {
    val rewards by viewModel.snapshot.collectAsStateWithLifecycle()
    var currentId by rememberSaveable { mutableStateOf<String?>(null) }
    var dismissedIds by remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(rewards.pendingTrophies, currentId, dismissedIds) {
        if (currentId == null) {
            currentId = rewards.pendingTrophies.firstOrNull { it !in dismissedIds }
        }
    }

    val trophy = currentId?.let { id -> HuniTrophies.all.firstOrNull { it.id == id } }
    if (trophy != null) {
        key(trophy.id) {
            AchievementCelebrationOverlay(
                trophy = trophy,
                bonusPoints = rewardTrophyBonus(trophy),
                onDismiss = {
                    dismissedIds = dismissedIds + trophy.id
                    currentId = null
                    viewModel.acknowledgeTrophy(trophy.id)
                },
            )
        }
    }
}

/**
 * The full-screen celebration. No card, no dialog surface: everything sits directly on a
 * 75% dimmed screen with light text in both themes.
 */
@Composable
fun AchievementCelebrationOverlay(
    trophy: TrophyDefinition,
    bonusPoints: Int = rewardTrophyBonus(trophy),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }

    val title = stringResource(trophy.titleRes)
    val description = stringResource(trophy.requirementRes)
    val unlockedText = stringResource(R.string.achievement_unlocked_title)
    val awesome = stringResource(R.string.achievement_awesome)
    val pointsText = stringResource(R.string.achievement_bonus_points, bonusPoints)
    val announcement = stringResource(
        R.string.achievement_celebration_description,
        title,
        description,
        bonusPoints,
    )

    val medalScale = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val glowAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val textAlpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val confettiProgress = remember { Animatable(0f) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        if (animationsEnabled) {
            glowAlpha.animateTo(1f, tween(durationMillis = 260))
            medalScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow),
            )
        }
    }
    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            kotlinx.coroutines.delay(380)
            confettiProgress.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            kotlinx.coroutines.delay(520)
            textAlpha.animateTo(1f, tween(durationMillis = 320))
        }
    }

    val particles = remember {
        val random = Random(20261223)
        List(44) {
            val angle = (-150f + random.nextFloat() * 120f) * (Math.PI.toFloat() / 180f)
            ConfettiParticle(
                angle = angle,
                speed = 0.35f + random.nextFloat() * 0.75f,
                color = ConfettiColors[it % ConfettiColors.size],
                width = 6f + random.nextFloat() * 6f,
                height = 10f + random.nextFloat() * 8f,
                spin = -540f + random.nextFloat() * 1080f,
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = announcement
            },
    ) {
        val medalSize: Dp = minOf(maxWidth * 0.44f, maxHeight * 0.40f).coerceAtLeast(120.dp)

        // One-time confetti burst. Skipped when system animations are off.
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = confettiProgress.value
                if (t <= 0f || t >= 1f) return@Canvas
                val origin = Offset(size.width / 2f, size.height * 0.40f)
                val unit = size.minDimension
                val baseW = 5.dp.toPx()
                val baseH = 8.dp.toPx()
                particles.forEach { particle ->
                    val distance = particle.speed * unit * t
                    val x = origin.x + cos(particle.angle) * distance
                    val y = origin.y + sin(particle.angle) * distance + unit * 0.55f * t * t
                    val alpha = (1f - t * t).coerceIn(0f, 1f)
                    rotate(degrees = particle.spin * t, pivot = Offset(x, y)) {
                        drawRoundRect(
                            color = particle.color.copy(alpha = alpha),
                            topLeft = Offset(x - (baseW * particle.width / 6f) / 2f, y - (baseH * particle.height / 10f) / 2f),
                            size = Size(baseW * particle.width / 6f, baseH * particle.height / 10f),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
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
                // Consume taps on the content so only outside taps dismiss the celebration.
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Soft glow and light rays behind the medal.
            Box(
                modifier = Modifier.size(medalSize * 1.75f),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val alpha = glowAlpha.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFB45C).copy(alpha = 0.55f * alpha),
                                Color(0xFFFF8A3D).copy(alpha = 0.22f * alpha),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 0.5f,
                        ),
                        radius = size.minDimension * 0.5f,
                        center = center,
                    )
                    val rayColor = Color(0xFFFFE2B8).copy(alpha = 0.28f * alpha)
                    val inner = size.minDimension * 0.20f
                    val outer = size.minDimension * 0.47f
                    repeat(12) { index ->
                        val angle = Math.toRadians(index * 30.0 + 15.0)
                        val dx = cos(angle).toFloat()
                        val dy = sin(angle).toFloat()
                        drawLine(
                            color = rayColor,
                            start = Offset(center.x + dx * inner, center.y + dy * inner),
                            end = Offset(center.x + dx * outer, center.y + dy * outer),
                            strokeWidth = 5.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                }
                Image(
                    painter = painterResource(trophy.drawableRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(medalSize)
                        .graphicsLayer {
                            scaleX = medalScale.value
                            scaleY = medalScale.value
                            alpha = glowAlpha.value.coerceAtLeast(if (animationsEnabled) 0f else 1f)
                        },
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = unlockedText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF4EA),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFFFF4EA).copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = pointsText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFFC58A),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                HuniPrimaryButton(
                    text = awesome,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 280.dp),
                )
            }
        }
    }
}

