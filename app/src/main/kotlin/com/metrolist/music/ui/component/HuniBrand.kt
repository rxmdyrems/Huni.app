/**
 * Huni brand components: mascot, wordmark, cards, buttons, and state placeholders.
 * Part of the v0.9.23 visual redesign.
 */
package com.metrolist.music.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.LocalOptionalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.ui.screens.rememberSystemAnimationsEnabled
import com.metrolist.music.ui.theme.HuniBrandColors
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Huni's distinct mascot illustrations, selected by the existing presentation states.
 */
enum class HuniExpression(@DrawableRes val res: Int) {
    HAPPY(R.drawable.huni_bird_happy),
    CURIOUS(R.drawable.huni_bird_curious),
    SINGING(R.drawable.huni_bird_singing),
    SLEEPING(R.drawable.huni_bird_sleeping),
    SURPRISED(R.drawable.huni_bird_surprised),
    CONCERNED(R.drawable.huni_bird_concerned),
    THUMBS_UP(R.drawable.huni_bird_thumbs_up),
}

private val HuniClosedEyeExpressions = setOf(
    HuniExpression.SINGING,
    HuniExpression.SLEEPING,
    HuniExpression.CONCERNED,
)

private const val HUNI_IDLE_SLEEP_MS = 45_000L

/**
 * Layered, reusable Huni mascot. The body, eyes and beak come from the existing bird art as
 * separate layers, so the still image matches the original drawables exactly. The same component
 * handles blinking, singing, idle sleep, touch bounce, loading pulse and reduced-motion mode.
 */
@Composable
private fun LegacyHuniMascot(
    expression: HuniExpression,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    contentDescription: String? = null,
    pulse: Boolean = false,
    reactToPlayback: Boolean = true,
    idleSleep: Boolean = true,
) {
    val animationsEnabled = rememberSystemAnimationsEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val animate = animationsEnabled && resumed

    val playerConnection = LocalOptionalPlayerConnection.current
    val isPlaying = if (reactToPlayback && playerConnection != null) {
        playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle().value
    } else {
        false
    }

    var idleSleeping by remember { mutableStateOf(false) }
    LaunchedEffect(isPlaying, idleSleep, reactToPlayback) {
        idleSleeping = false
        if (!reactToPlayback || !idleSleep || isPlaying) return@LaunchedEffect
        delay(HUNI_IDLE_SLEEP_MS)
        idleSleeping = true
    }

    var tapCount by remember { mutableIntStateOf(0) }
    var surprised by remember { mutableStateOf(false) }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        if (!animate) return@LaunchedEffect
        surprised = true
        bounce.snapTo(1.10f)
        bounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
        delay(350)
        surprised = false
    }

    val effectiveExpression = when {
        surprised -> HuniExpression.SURPRISED
        reactToPlayback && isPlaying -> HuniExpression.SINGING
        reactToPlayback && idleSleeping -> HuniExpression.SLEEPING
        else -> expression
    }
    val closedEyes = effectiveExpression in HuniClosedEyeExpressions

    // Blink only on open-eye art, every 3 to 6 seconds, and never while the screen is inactive.
    val eyeScale = remember { Animatable(1f) }
    LaunchedEffect(animate, closedEyes, effectiveExpression) {
        eyeScale.snapTo(1f)
        if (!animate || closedEyes) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(3000L, 6001L))
            eyeScale.animateTo(0.08f, tween(durationMillis = 70))
            eyeScale.animateTo(1f, tween(durationMillis = 90))
        }
    }

    val singing = animate && effectiveExpression == HuniExpression.SINGING
    val singAmount = if (singing) {
        val transition = rememberInfiniteTransition(label = "huniSing")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 520, easing = LinearEasing), RepeatMode.Reverse),
            label = "huniSingAmount",
        ).value
    } else {
        0f
    }

    val pulseAmount = if (animate && pulse) {
        val transition = rememberInfiniteTransition(label = "huniPulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 260), RepeatMode.Reverse),
            label = "huniPulseAmount",
        ).value
    } else {
        0f
    }

    val description = contentDescription
    val scale = bounce.value * (1f + 0.06f * pulseAmount)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(28))
            .pointerInput(Unit) { detectTapGestures(onTap = { if (animate) tapCount++ }) }
            .semantics { if (description != null) this.contentDescription = description }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = -(size.toPx() * 0.035f) * singAmount
            },
    ) {
        Image(
            painter = painterResource(R.drawable.huni_bird_body),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Image(
            painter = painterResource(if (closedEyes) R.drawable.huni_bird_eyes_closed else R.drawable.huni_bird_eyes_open),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleY = eyeScale.value
                transformOrigin = TransformOrigin(0.5f, 0.55f)
            },
            contentScale = ContentScale.Fit,
        )
        Image(
            painter = painterResource(R.drawable.huni_bird_beak),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleY = 1f - 0.55f * singAmount
                transformOrigin = TransformOrigin(0.5f, 0.64f)
            },
            contentScale = ContentScale.Fit,
        )
    }
}

/** Huni wordmark image with the orange music note accent. */
@Composable
fun HuniWordmark(
    modifier: Modifier = Modifier,
    fontSize: Int = 30,
) {
    Image(
        painter = painterResource(R.drawable.huni_wordmark),
        contentDescription = "Huni",
        modifier = modifier
            .height((fontSize * 1.5f).dp)
            .aspectRatio(2172f / 724f),
        contentScale = ContentScale.Fit,
    )
}

/** Soft rounded card used for grouped content across the redesigned screens. */
@Composable
fun HuniCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentPadding: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    val base = modifier
        .clip(shape)
        .background(containerColor)
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), shape)
    Surface(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base,
        shape = shape,
        color = Color.Transparent,
    ) {
        Box(Modifier.padding(contentPadding)) { content() }
    }
}

@Composable
fun HuniPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun HuniSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Brand banner: a deep charcoal card with warm orange glow, a mascot, and a short message.
 * Great for Home, Settings, Search, and other discovery surfaces.
 */
@Composable
fun HuniMascotBanner(
    expression: HuniExpression,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        HuniBrandColors.DeepCharcoal,
                        HuniBrandColors.CharcoalRaised,
                    ),
                ),
            )
            .border(1.dp, HuniBrandColors.WarmOrange.copy(alpha = 0.28f), shape)
            .padding(start = 20.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = HuniBrandColors.Cream,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HuniBrandColors.Cream.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (actionLabel != null && onActionClick != null) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(HuniBrandColors.WarmOrange)
                            .clickable(onClick = onActionClick)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF1B1208),
                        )
                    }
                }
            }
            HuniBuddy(expression = expression, size = 104.dp)
        }
    }
}

/** Small orange pill badge (e.g. update available, version). */
@Composable
fun HuniPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    borderColor: Color? = null,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(50)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1)
    }
}

/** Friendly error state with the concerned mascot and an optional retry action. */
@Composable
fun HuniErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HuniBuddy(expression = HuniExpression.CONCERNED, size = 128.dp)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (retryLabel != null && onRetry != null) {
            Spacer(Modifier.height(4.dp))
            HuniPrimaryButton(text = retryLabel, onClick = onRetry)
        }
    }
}

/** Small circular icon chip with the brand's warm container color. */
@Composable
fun HuniIconBadge(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

/** Text style helper for brand headings. */
val HuniBrandTitleStyle: TextStyle
    @Composable get() = MaterialTheme.typography.headlineSmall
