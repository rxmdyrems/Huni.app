package com.metrolist.music.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.LocalOptionalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.UserAvatarKey
import com.metrolist.music.ui.screens.rememberSystemAnimationsEnabled
import com.metrolist.music.utils.AvatarStore
import com.metrolist.music.utils.CosmeticCatalog
import com.metrolist.music.utils.rememberPreference
import kotlin.math.sin
import kotlin.random.Random

private val BuddyColors = mapOf(
    "avatar_amber" to Color(0xFFF27A22),
    "avatar_violet" to Color(0xFFA78BFA),
    "avatar_green" to Color(0xFF6FD98C),
    "avatar_maroon" to Color(0xFFE5707E),
    "avatar_ocean" to Color(0xFF6CB8FF),
    "avatar_teal" to Color(0xFF4FD6C8),
    "avatar_rose" to Color(0xFFFF8FB8),
    "avatar_orange" to Color(0xFFFF9C86),
    "avatar_indigo" to Color(0xFF8C9EFF),
    "avatar_slate" to Color(0xFFCBD5E1),
    "avatar_mint" to Color(0xFF6FD9AE),
    "avatar_coral" to Color(0xFFFF9C86),
)

private val BuddyBubbleLines = listOf(
    "La la la~", "Nice pick!", "Good vibes only", "This one is a bop",
    "Sing along?", "Feeling this beat", "Cozy tunes", "Sweet melody",
)

@Composable
fun HuniBuddy(
    expression: HuniExpression = HuniExpression.HAPPY,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    contentDescription: String? = null,
    pulse: Boolean = false,
    reactToPlayback: Boolean = true,
    idleSleep: Boolean = true,
    glowPulse: Boolean = false,
) {
    val context = LocalContext.current
    val avatarId by rememberPreference(UserAvatarKey, "avatar_amber")
    val buddyPreset = AvatarStore.fallbackPreset(avatarId)
    val birdColor = BuddyColors[buddyPreset] ?: Color(0xFFF27A22)
    val cosmetics = rememberCosmeticsSnapshot()
    val hat = cosmetics.equippedHat?.let { CosmeticCatalog.hatById[it] }
    val glasses = cosmetics.equippedGlasses?.let { CosmeticCatalog.glassesById[it] }
    val frame = cosmetics.equippedFrame?.let { CosmeticCatalog.frameById[it] }

    val animationsEnabled = rememberSystemAnimationsEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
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
    } else false

    var idleSleeping by remember { mutableStateOf(false) }
    LaunchedEffect(isPlaying, idleSleep, reactToPlayback) {
        idleSleeping = false
        if (!reactToPlayback || !idleSleep || isPlaying) return@LaunchedEffect
        kotlinx.coroutines.delay(45_000)
        idleSleeping = true
    }

    var tapCount by remember { mutableIntStateOf(0) }
    var bubble by remember { mutableStateOf<String?>(null) }
    val bounce = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        if (!animate) return@LaunchedEffect
        bounce.snapTo(1.10f)
        bounce.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium))
        bubble = BuddyBubbleLines.random()
        kotlinx.coroutines.delay(2000)
        bubble = null
    }

    val singing = animate && reactToPlayback && isPlaying
    val singAmount = if (singing) {
        val transition = rememberInfiniteTransition(label = "buddySing")
        transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "buddySingAmount",
        ).value
    } else 0f

    val pulseAmount = if (animate && pulse) {
        val transition = rememberInfiniteTransition(label = "buddyPulse")
        transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(260), RepeatMode.Reverse),
            label = "buddyPulseAmount",
        ).value
    } else 0f

    val closedEyes = reactToPlayback && (isPlaying || idleSleeping)

    val scale = bounce.value * (1f + 0.06f * pulseAmount)

    val density = androidx.compose.ui.platform.LocalDensity.current
    val pxSize = with(density) { size.toPx() }
    Box(
        modifier = modifier
            .size(size)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .pointerInput(Unit) { detectTapGestures(onTap = { if (animate) tapCount++ }) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = -(pxSize * 0.035f) * singAmount
            },
    ) {
        // bubble
        bubble?.let { text ->
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-8).dp),
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 4.dp),
                color = Color(0xFFFFF4E6),
                shadowElevation = 3.dp,
            ) {
                Text(text = text, style = MaterialTheme.typography.labelSmall, color = Color(0xFF241B2F), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), textAlign = TextAlign.Center)
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val side = minOf(maxWidth, maxHeight)
            val unit = side / 148f
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(side)) {
                    // glow
                    val glowColor = frame?.glowColor?.let { Color(it) }
                    if (frame != null && glowColor != null) {
                        val pulseAlpha = if (glowPulse && animate) {
                            val t = rememberInfiniteTransition(label = "buddyGlow")
                            t.animateFloat(initialValue = 0.62f, targetValue = 1f, animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "buddyGlowAlpha").value
                        } else 1f
                        val baseAlpha = when (frame.glowLevel) { 3 -> 0.62f; 2 -> 0.50f; else -> 0.36f }
                        Canvas(Modifier.matchParentSize()) {
                            val center = Offset(this.size.width / 2f, this.size.height / 2f)
                            val radius = minOf(this.size.width, this.size.height) * 0.50f
                            drawCircle(brush = androidx.compose.ui.graphics.Brush.radialGradient(colorStops = arrayOf(0f to glowColor.copy(alpha = baseAlpha * pulseAlpha), 0.55f to glowColor.copy(alpha = baseAlpha * 0.45f * pulseAlpha), 1f to Color.Transparent), center = center, radius = radius), radius = radius, center = center)
                        }
                    }

                    val birdShape = if (frame != null) CircleShape else RoundedCornerShape(unit * 24f)
                    Box(
                        modifier = Modifier.align(Alignment.TopStart).offset(x = unit * 24f, y = unit * 24f).size(unit * 100f).clip(birdShape),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val w = this.size.width
                            val s = w / 100f
                            // body
                            val bodyPath = Path().apply {
                                moveTo(5f * s, 100f * s)
                                cubicTo(5f * s, 46f * s, 24f * s, 24f * s, 50f * s, 24f * s)
                                cubicTo(76f * s, 24f * s, 95f * s, 46f * s, 95f * s, 100f * s)
                                close()
                            }
                            drawPath(bodyPath, color = birdColor)
                            // tuft
                            val tuftPath = Path().apply {
                                moveTo(48f * s, 26f * s)
                                cubicTo(40f * s, 14f * s, 50f * s, 4f * s, 62f * s, 8f * s)
                                cubicTo(54f * s, 12f * s, 55f * s, 18f * s, 58f * s, 26f * s)
                                close()
                            }
                            drawPath(tuftPath, color = birdColor)
                            if (hat != null && hat.hidesTuft && !AvatarStore.isCustomAvatarId(avatarId)) {
                                // cover tuft
                                drawRect(color = Color(0xFF241B2F), topLeft = Offset(40f * s, 4f * s), size = Size(22f * s, 22f * s))
                            }
                            // eyes
                            if (closedEyes) {
                                val stroke = Stroke(width = 5f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                val p1 = Path().apply { moveTo(20f * s, 58f * s); quadraticTo(30f * s, 44f * s, 40f * s, 58f * s) }
                                val p2 = Path().apply { moveTo(60f * s, 58f * s); quadraticTo(70f * s, 44f * s, 80f * s, 58f * s) }
                                drawPath(p1, color = Color(0xFF241B2F), style = stroke)
                                drawPath(p2, color = Color(0xFF241B2F), style = stroke)
                            } else {
                                drawCircle(Color(0xFFFFF4E6), radius = 19f * s, center = Offset(30f * s, 56f * s))
                                drawCircle(Color(0xFFFFF4E6), radius = 19f * s, center = Offset(70f * s, 56f * s))
                                drawCircle(Color(0xFF241B2F), radius = 11f * s, center = Offset(29f * s, 55f * s))
                                drawCircle(Color(0xFF241B2F), radius = 11f * s, center = Offset(69f * s, 55f * s))
                                drawCircle(Color.White, radius = 4f * s, center = Offset(34f * s, 51f * s))
                                drawCircle(Color.White, radius = 4f * s, center = Offset(74f * s, 51f * s))
                            }
                            // beak
                            val beak = Path().apply {
                                moveTo(42f * s, 68f * s)
                                quadraticTo(50f * s, 63f * s, 58f * s, 68f * s)
                                lineTo(50f * s, 81f * s)
                                close()
                            }
                            drawPath(beak, color = Color(0xFFFFB52E))
                        }
                    }
                    if (glasses?.drawableRes != null) {
                        Image(painter = painterResource(glasses.drawableRes), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.TopStart).offset(x = unit * 24f, y = unit * 24f).size(unit * 100f))
                    }
                    if (hat?.drawableRes != null) {
                        Image(painter = painterResource(hat.drawableRes), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.TopStart).offset(x = unit * 18f, y = unit * 0f).size(width = unit * 112f, height = unit * 128f))
                    }
                    if (frame?.drawableRes != null) {
                        Image(painter = painterResource(frame.drawableRes), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.TopStart).size(side))
                    }
                }
            }
        }
    }
}


