package com.metrolist.music.ui.component

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.screens.Screens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

/** Snapshot of the content behind the navigation bar. */
class BackdropState {
    var layer: GraphicsLayer? = null
    var originX = 0f
    var originY = 0f
    var x = 0f
    var y = 0f
}

fun Modifier.backdropSource(state: BackdropState): Modifier =
    this
        .onGloballyPositioned { coordinates ->
            state.originX = coordinates.positionInRoot().x
            state.originY = coordinates.positionInRoot().y
        }
        .drawWithContent {
            val layer = state.layer
            if (layer != null) {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            } else {
                drawContent()
            }
        }

@Composable
internal fun rememberBackdropState(): BackdropState {
    val state = remember { BackdropState() }
    val layer = rememberGraphicsLayer()
    state.layer = layer
    return state
}

@Composable
internal fun GlassBackdrop(
    backdrop: BackdropState?,
    modifier: Modifier = Modifier,
    shape: Shape,
    liquid: Boolean,
    pureBlack: Boolean = false,
    blurRadius: Dp = if (liquid) 36.dp else 16.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val base = if (pureBlack) Color.Black else scheme.surface
    val blurAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop?.layer != null
    val solid = if (liquid && !blurAvailable) {
        if (pureBlack) Color(0xFF161616) else scheme.surfaceContainerHigh
    } else {
        base.copy(alpha = if (liquid) 0.86f else 0.94f)
    }
    val frosted = if (scheme.surface.luminance() < 0.5f) Color.Black else Color.White
    val tint = if (liquid) {
        Brush.verticalGradient(
            listOf(
                frosted.copy(alpha = 0.52f),
                frosted.copy(alpha = 0.24f),
                frosted.copy(alpha = 0.40f),
            ),
        )
    } else {
        Brush.verticalGradient(
            listOf(
                (if (pureBlack) Color(0xFF101010) else scheme.surface).copy(alpha = 0.80f),
                scheme.surfaceVariant.copy(alpha = 0.86f),
                base.copy(alpha = 0.95f),
            ),
        )
    }
    val rim = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (liquid) 0.66f else 0.28f),
            Color.White.copy(alpha = if (liquid) 0.12f else 0.06f),
            scheme.primary.copy(alpha = if (liquid) 0.30f else 0.14f),
        ),
    )
    Box(modifier.clip(shape)) {
        Box(Modifier.matchParentSize().background(solid, shape))
        if (blurAvailable) {
            Box(
                Modifier
                    .matchParentSize()
                    .onGloballyPositioned { coordinates ->
                        backdrop!!.x = coordinates.positionInRoot().x
                        backdrop.y = coordinates.positionInRoot().y
                    }
                    .graphicsLayer {
                        val radius = blurRadius.toPx()
                        renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                        this.shape = shape
                        clip = true
                    }
                    .drawBehind {
                        val state = backdrop ?: return@drawBehind
                        val layer = state.layer ?: return@drawBehind
                        translate(state.originX - state.x, state.originY - state.y) {
                            drawLayer(layer)
                        }
                    },
            )
        }
        if (liquid) {
            Box(Modifier.matchParentSize().background(base.copy(alpha = if (pureBlack) 0.78f else 0.68f), shape))
        }
        Box(Modifier.matchParentSize().background(tint, shape))
        Box(Modifier.matchParentSize().border(1.dp, rim, shape))
        if (liquid) GlassSpecular(Modifier.matchParentSize())
    }
}

@Composable
internal fun GlassSpecular(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.70f), accent.copy(alpha = 0.28f), Color.Transparent),
            ),
            start = Offset(size.width * 0.12f, 2.dp.toPx()),
            end = Offset(size.width * 0.88f, 2.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.14f),
                radius = size.width * 0.46f,
            ),
            radius = size.width * 0.46f,
            center = Offset(size.width * 0.82f, size.height * 0.14f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.16f, size.height * 0.86f),
                radius = size.width * 0.38f,
            ),
            radius = size.width * 0.38f,
            center = Offset(size.width * 0.16f, size.height * 0.86f),
        )
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
            ),
            start = Offset(size.width * 0.18f, size.height - 1.5.dp.toPx()),
            end = Offset(size.width * 0.82f, size.height - 1.5.dp.toPx()),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun MenuGlyph(
    progress: Float,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(24.dp).graphicsLayer { rotationZ = progress * 90f }) {
        val lineWidth = 2.2.dp.toPx()
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val halfLength = 8.dp.toPx()
        val gap = 6.dp.toPx()
        drawLine(
            tint,
            Offset(centerX - halfLength, centerY - gap),
            Offset(centerX + halfLength, centerY - gap + 2f * gap * progress),
            lineWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            tint,
            Offset(centerX - halfLength, centerY + gap),
            Offset(centerX + halfLength, centerY + gap - 2f * gap * progress),
            lineWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            tint.copy(alpha = 1f - progress),
            Offset(centerX - halfLength, centerY),
            Offset(centerX + halfLength, centerY),
            lineWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun HuniTabItem(
    screen: Screens,
    selected: Boolean,
    labelAlpha: Float,
    scale: Float,
    iconSize: Dp,
    onSearchLongClick: (() -> Unit)?,
    onHomeLongHold: (() -> Unit)?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val contentColor = MaterialTheme.colorScheme.onSurface
    val selectedColor = MaterialTheme.colorScheme.primary
    val label = stringResource(screen.titleId)
    val iconRes = if (selected) screen.iconIdActive else screen.iconIdInactive
    val isSearchItem = screen == Screens.Search && onSearchLongClick != null
    val isHomeHoldItem = screen == Screens.Home && onHomeLongHold != null
    val interactionSource = remember { MutableInteractionSource() }

    if (isSearchItem || isHomeHoldItem) {
        LaunchedEffect(interactionSource) {
            var isLongClick = false
            interactionSource.interactions.collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        isLongClick = false
                        delay(if (isHomeHoldItem) 15_000L else viewConfiguration.longPressTimeoutMillis)
                        isLongClick = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isHomeHoldItem) onHomeLongHold?.invoke() else onSearchLongClick?.invoke()
                    }
                    is PressInteraction.Release -> {
                        if (!isLongClick) {
                            if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onItemClick(screen, selected)
                        }
                    }
                    is PressInteraction.Cancel -> isLongClick = false
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interactionSource, indication = null) {
                if (!isSearchItem && !isHomeHoldItem) {
                    if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onItemClick(screen, selected)
                }
            }
            .semantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = if (selected) selectedColor else contentColor.copy(alpha = 0.76f),
            )
            if (labelAlpha > 0.01f) {
                Text(
                    text = label,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                    color = if (selected) selectedColor else contentColor.copy(alpha = 0.80f),
                    modifier = Modifier
                        .graphicsLayer { alpha = labelAlpha }
                        .padding(horizontal = 2.dp),
                )
            }
        }
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue


@Composable
internal fun HuniDockNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    onMenuClick: () -> Unit,
    menuExpanded: Boolean,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
    bottomInset: Dp = 0.dp,
    collapseOnScroll: Boolean = true,
    keepExpanded: Boolean = false,
    fluidInteraction: Boolean = true,
    collapseProgress: Float = 0f,
    backdrop: BackdropState? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val largeText = LocalDensity.current.fontScale > 1.35f
    val collapseFraction by animateFloatAsState(
        targetValue = if (collapseOnScroll && !keepExpanded) collapseProgress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "dockCollapse",
    )
    val menuProgress by animateFloatAsState(
        targetValue = if (menuExpanded) 1f else 0f,
        animationSpec = if (fluidInteraction) spring(dampingRatio = 0.78f, stiffness = 440f) else tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "dockMenu",
    )
    val metrics = navigationDockMetrics(
        collapseFraction = collapseFraction,
        compact = slimNav || largeText,
        keepExpanded = keepExpanded || !collapseOnScroll,
    )
    val labelAlpha = if (largeText) 0f else metrics.labelAlpha
    val selectedIndex = remember(currentRoute, navigationItems) {
        navigationItems.indexOfFirst { isRouteSelected(currentRoute, it.route, navigationItems) }.coerceAtLeast(0)
    }
    val half = navigationItems.size / 2
    val first = navigationItems.take(half)
    val rest = navigationItems.drop(half)
    val dockHeight = metrics.heightDp.dp
    val menuSize = metrics.menuSizeDp.dp
    val shape = RoundedCornerShape(26.dp)

    Box(modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = bottomInset + 12.dp),
        ) {
            val openSide = if (maxWidth > 520.dp) (maxWidth - 520.dp) / 2 else 16.dp
            val shutWidth = (navigationItems.size * 48 + 74).dp
            val shutSide = maxOf(openSide, (maxWidth - shutWidth) / 2)
            val side = lerp(openSide, shutSide, collapseFraction.coerceIn(0f, 1f))
            Box(Modifier.fillMaxWidth().padding(horizontal = side)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(dockHeight)
                        .shadow(18.dp, shape, clip = false)
                        .clip(shape),
                ) {
                    GlassBackdrop(
                        backdrop = backdrop,
                        modifier = Modifier.matchParentSize(),
                        shape = shape,
                        liquid = false,
                        pureBlack = pureBlack,
                    )
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            first.forEach { screen ->
                                val index = navigationItems.indexOf(screen)
                                val selected = index == selectedIndex
                                val scale by animateFloatAsState(
                                    targetValue = if (selected && fluidInteraction) 1.06f else 1f,
                                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 520f),
                                    label = "dockScale$index",
                                )
                                HuniTabItem(
                                    screen = screen,
                                    selected = selected,
                                    labelAlpha = labelAlpha,
                                    scale = scale,
                                    iconSize = 24.dp,
                                    onSearchLongClick = onSearchLongClick,
                                    onHomeLongHold = onHomeLongHold,
                                    onItemClick = onItemClick,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.width(menuSize + 8.dp))
                        Row(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rest.forEach { screen ->
                                val index = navigationItems.indexOf(screen)
                                val selected = index == selectedIndex
                                val scale by animateFloatAsState(
                                    targetValue = if (selected && fluidInteraction) 1.06f else 1f,
                                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 520f),
                                    label = "dockScale$index",
                                )
                                HuniTabItem(
                                    screen = screen,
                                    selected = selected,
                                    labelAlpha = labelAlpha,
                                    scale = scale,
                                    iconSize = 24.dp,
                                    onSearchLongClick = onSearchLongClick,
                                    onHomeLongHold = onHomeLongHold,
                                    onItemClick = onItemClick,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-4).dp)
                        .size(menuSize)
                        .shadow(12.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMenuClick()
                        }
                        .semantics {
                            contentDescription = if (menuExpanded) "Close menu" else "Menu"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MenuGlyph(progress = menuProgress, tint = scheme.onPrimary)
                }
            }
        }
    }
}


@Composable
internal fun HuniLiquidGlassBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    onMenuClick: () -> Unit,
    menuExpanded: Boolean,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
    bottomInset: Dp = 0.dp,
    collapseOnScroll: Boolean = true,
    keepExpanded: Boolean = false,
    fluidInteraction: Boolean = true,
    collapseProgress: Float = 0f,
    backdrop: BackdropState? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val largeText = LocalDensity.current.fontScale > 1.35f
    val collapseFraction by animateFloatAsState(
        targetValue = if (collapseOnScroll && !keepExpanded) collapseProgress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "liquidCollapse",
    )
    val menuProgress by animateFloatAsState(
        targetValue = if (menuExpanded) 1f else 0f,
        animationSpec = if (fluidInteraction) spring(dampingRatio = 0.78f, stiffness = 440f) else tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "liquidMenu",
    )
    val labelAlpha = if (largeText) 0f else (1f - collapseFraction).coerceIn(0f, 1f)
    val barHeight = if (largeText || slimNav) {
        lerp(56.dp, 48.dp, collapseFraction.coerceIn(0f, 1f))
    } else {
        lerp(60.dp, 48.dp, collapseFraction.coerceIn(0f, 1f))
    }
    val menuSize = if (largeText) 52.dp else lerp(56.dp, 48.dp, collapseFraction.coerceIn(0f, 1f))
    val selectedIndex = remember(currentRoute, navigationItems) {
        navigationItems.indexOfFirst { isRouteSelected(currentRoute, it.route, navigationItems) }.coerceAtLeast(0)
    }
    val itemCount = navigationItems.size.coerceAtLeast(1)
    var dragFraction by remember { mutableFloatStateOf(-1f) }
    val latestItems = rememberUpdatedState(navigationItems)
    val latestRoute = rememberUpdatedState(currentRoute)
    val latestOnItemClick = rememberUpdatedState(onItemClick)

    Box(modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = bottomInset + 12.dp),
        ) {
            val maxDockWidth = 520.dp
            val side = if (maxWidth > maxDockWidth) (maxWidth - maxDockWidth) / 2 else 12.dp
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = side),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f).height(barHeight)) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val itemWidth = maxWidth / itemCount
                        Box(Modifier.matchParentSize().shadow(22.dp, RoundedCornerShape(30.dp), clip = false)) {
                            GlassBackdrop(
                                backdrop = backdrop,
                                modifier = Modifier.matchParentSize(),
                                shape = RoundedCornerShape(30.dp),
                                liquid = true,
                                pureBlack = pureBlack,
                                blurRadius = 36.dp,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(navigationItems, fluidInteraction, largeText) {
                                    if (!fluidInteraction || largeText) return@pointerInput
                                    val itemWidthPx = size.width.toFloat() / itemCount
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var draggingLens = false
                                        var lastIndex = -1
                                        try {
                                            while (true) {
                                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                val dx = change.position.x - down.position.x
                                                val dy = change.position.y - down.position.y
                                                if (!draggingLens && dx * dx + dy * dy > viewConfiguration.touchSlop * viewConfiguration.touchSlop) {
                                                    draggingLens = true
                                                }
                                                if (draggingLens) {
                                                    val latest = latestItems.value
                                                    val index = (change.position.x / itemWidthPx).toInt().coerceIn(0, latest.lastIndex)
                                                    dragFraction = (change.position.x / itemWidthPx).coerceIn(0f, latest.lastIndex.toFloat())
                                                    if (index != lastIndex) {
                                                        lastIndex = index
                                                        val screen = latest[index]
                                                        val selected = isRouteSelected(latestRoute.value, screen.route, latest)
                                                        if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        latestOnItemClick.value(screen, selected)
                                                    }
                                                    change.consume()
                                                }
                                            }
                                        } finally {
                                            dragFraction = -1f
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            navigationItems.forEachIndexed { index, screen ->
                                val selected = index == selectedIndex
                                val scale by animateFloatAsState(
                                    targetValue = if (selected) 1.08f else 1f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                                    label = "liquidTabScale$index",
                                )
                                HuniTabItem(
                                    screen = screen,
                                    selected = selected,
                                    labelAlpha = labelAlpha,
                                    scale = scale,
                                    iconSize = 22.dp,
                                    onSearchLongClick = onSearchLongClick,
                                    onHomeLongHold = onHomeLongHold,
                                    onItemClick = onItemClick,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(menuSize)
                        .shadow(22.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMenuClick()
                        }
                        .semantics {
                            contentDescription = if (menuExpanded) "Close menu" else "Menu"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    GlassBackdrop(
                        backdrop = backdrop,
                        modifier = Modifier.matchParentSize(),
                        shape = CircleShape,
                        liquid = true,
                        pureBlack = pureBlack,
                        blurRadius = 36.dp,
                    )
                    MenuGlyph(
                        progress = menuProgress,
                        tint = if (pureBlack) Color.White else scheme.onSurface,
                    )
                }
            }
        }
    }
}


/** Menu panel that opens above the navigation bar while the menu button shows its morphed close icon. */
@Composable
internal fun NavigationMenuPopup(
    expanded: Boolean = true,
    bottomOffset: Dp,
    liquid: Boolean = false,
    backdrop: BackdropState? = null,
    fluidInteraction: Boolean = true,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (fluidInteraction) {
            spring(dampingRatio = 0.82f, stiffness = 420f)
        } else {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        },
        label = "navMenuProgress",
    )
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = {
            if (expanded) onDismiss()
        },
        properties = PopupProperties(focusable = true, dismissOnBackPress = expanded, dismissOnClickOutside = false),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val horizontalMargin = 16.dp
            val topMargin = 24.dp
            val maxPanelHeight = (maxHeight - topMargin - bottomOffset - 8.dp).coerceAtLeast(240.dp)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 0.28f * progress }
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (expanded) onDismiss()
                        },
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = horizontalMargin, end = horizontalMargin, bottom = bottomOffset + 8.dp)
                    .graphicsLayer {
                        alpha = progress
                        if (fluidInteraction) {
                            scaleX = 0.97f + 0.03f * progress
                            scaleY = 0.90f + 0.10f * progress
                            translationY = (1f - progress) * 36.dp.toPx()
                        } else {
                            scaleX = 1f
                            scaleY = 1f
                            translationY = (1f - progress) * 20.dp.toPx()
                        }
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .fillMaxHeight(0.86f)
                    .heightIn(max = maxPanelHeight),
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (liquid) {
                                Modifier
                            } else {
                                Modifier.shadow(20.dp, RoundedCornerShape(28.dp), clip = false)
                            },
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .then(
                            if (liquid) {
                                Modifier
                            } else {
                                Modifier
                                    .background(scheme.surfaceContainerHigh)
                                    .border(1.dp, scheme.outline.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    if (liquid) {
                        GlassBackdrop(
                            backdrop = backdrop,
                            modifier = Modifier.matchParentSize(),
                            shape = RoundedCornerShape(28.dp),
                            liquid = true,
                            pureBlack = false,
                            blurRadius = 36.dp,
                        )
                    }
                    content()
                }
            }
        }
    }
}
