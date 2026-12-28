package com.metrolist.music.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.metrolist.music.constants.NavigationBarStyle
import com.metrolist.music.ui.screens.Screens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
    onMenuClick: () -> Unit = {},
    menuExpanded: Boolean = false,
    bottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    glassStyle: Boolean = true,
    collapseOnScroll: Boolean = true,
    keepExpanded: Boolean = false,
    fluidInteraction: Boolean = true,
    collapseProgress: Float = 0f,
    style: NavigationBarStyle = NavigationBarStyle.DOCK,
    backdrop: BackdropState? = null,
    onMenuDismiss: () -> Unit = {},
    menuPanel: (@Composable () -> Unit)? = null,
) {
    when (style) {
        NavigationBarStyle.CLASSIC -> ClassicNavigationBar(
            navigationItems = navigationItems,
            currentRoute = currentRoute,
            onItemClick = onItemClick,
            modifier = modifier,
            pureBlack = pureBlack,
            slimNav = slimNav,
            onSearchLongClick = onSearchLongClick,
            onHomeLongHold = onHomeLongHold,
            onMenuClick = onMenuClick,
            menuExpanded = menuExpanded,
            bottomInset = bottomInset,
            glassStyle = glassStyle,
            collapseOnScroll = collapseOnScroll,
            keepExpanded = keepExpanded,
            fluidInteraction = fluidInteraction,
            collapseProgress = collapseProgress,
        )
        NavigationBarStyle.DOCK -> HuniDockNavigationBar(
            navigationItems = navigationItems,
            currentRoute = currentRoute,
            onItemClick = onItemClick,
            modifier = modifier,
            pureBlack = pureBlack,
            slimNav = slimNav,
            onSearchLongClick = onSearchLongClick,
            onHomeLongHold = onHomeLongHold,
            onMenuClick = onMenuClick,
            menuExpanded = menuExpanded,
            bottomInset = bottomInset,
            collapseOnScroll = collapseOnScroll,
            keepExpanded = keepExpanded,
            fluidInteraction = fluidInteraction,
            collapseProgress = collapseProgress,
            backdrop = backdrop,
        )
        NavigationBarStyle.LIQUID -> HuniLiquidGlassBar(
            navigationItems = navigationItems,
            currentRoute = currentRoute,
            onItemClick = onItemClick,
            modifier = modifier,
            pureBlack = pureBlack,
            onSearchLongClick = onSearchLongClick,
            onHomeLongHold = onHomeLongHold,
            onMenuClick = onMenuClick,
            menuExpanded = menuExpanded,
            bottomInset = bottomInset,
            collapseOnScroll = collapseOnScroll,
            keepExpanded = keepExpanded,
            fluidInteraction = fluidInteraction,
            collapseProgress = collapseProgress,
            backdrop = backdrop,
            slimNav = slimNav,
        )
    }
    // Keep the popup composed briefly after it closes so the collapse animation can play.
    var menuPresent by remember { mutableStateOf(false) }
    LaunchedEffect(menuExpanded) {
        if (menuExpanded) {
            menuPresent = true
        } else {
            kotlinx.coroutines.delay(300)
            menuPresent = false
        }
    }
    if (menuPresent && menuPanel != null) {
        NavigationMenuPopup(
            expanded = menuExpanded,
            bottomOffset = bottomInset + if (style == NavigationBarStyle.LIQUID) 80.dp else 86.dp,
            liquid = style == NavigationBarStyle.LIQUID,
            backdrop = backdrop,
            fluidInteraction = fluidInteraction,
            onDismiss = onMenuDismiss,
            content = menuPanel,
        )
    }
}

@Composable
private fun HuniCapsuleNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
    slimNav: Boolean,
    onSearchLongClick: (() -> Unit)?,
    onHomeLongHold: (() -> Unit)?,
    onMenuClick: () -> Unit,
    menuExpanded: Boolean,
    bottomInset: androidx.compose.ui.unit.Dp,
    collapseOnScroll: Boolean,
    keepExpanded: Boolean,
    fluidInteraction: Boolean,
    collapseProgress: Float,
    liquid: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (pureBlack) Color.Black else scheme.surface
    val contentColor = if (pureBlack) Color.White else scheme.onSurface
    val selectedColor = scheme.primary
    val outline = scheme.outline.copy(alpha = if (liquid) 0.32f else 0.58f)
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val largeText = LocalDensity.current.fontScale > 1.35f
    val collapseFraction by animateFloatAsState(
        targetValue = if (collapseOnScroll && !keepExpanded) collapseProgress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "capsuleNavCollapse",
    )
    val menuProgress by animateFloatAsState(
        targetValue = if (menuExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 440f),
        label = "capsuleMenuMorph",
    )
    val iconsOnlyAmount = if (largeText) 1f else collapseFraction
    val labelAlpha = (1f - iconsOnlyAmount).coerceIn(0f, 1f)
    val capsuleHeight =
        if (largeText || slimNav) {
            lerp(56.dp, 48.dp, collapseFraction.coerceIn(0f, 1f))
        } else {
            lerp(66.dp, 52.dp, collapseFraction.coerceIn(0f, 1f))
        }
    val menuSize = capsuleHeight
    val selectedIndex = remember(currentRoute, navigationItems) {
        navigationItems.indexOfFirst { isRouteSelected(currentRoute, it.route, navigationItems) }.coerceAtLeast(0)
    }
    var dragPosition by remember { mutableFloatStateOf(-1f) }
    val latestItems = rememberUpdatedState(navigationItems)
    val latestRoute = rememberUpdatedState(currentRoute)
    val latestOnItemClick = rememberUpdatedState(onItemClick)

    Box(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = bottomInset + 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = lerp(0.dp, if (liquid) 10.dp else 18.dp, collapseFraction.coerceIn(0f, 1f)))
                    .height(capsuleHeight)
                    .shadow(if (liquid) 24.dp else 18.dp, RoundedCornerShape(32.dp), clip = false)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        if (liquid) {
                            Brush.verticalGradient(
                                listOf(
                                    scheme.surface.copy(alpha = 0.90f),
                                    scheme.surfaceVariant.copy(alpha = 0.95f),
                                    containerColor,
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    (if (pureBlack) Color(0xFF101010) else scheme.surface).copy(alpha = 0.94f),
                                    scheme.surfaceVariant.copy(alpha = 0.98f),
                                    containerColor,
                                ),
                            )
                        },
                    )
                    .border(1.dp, outline, RoundedCornerShape(32.dp))
                    .pointerInput(navigationItems, fluidInteraction) {
                        if (!fluidInteraction) return@pointerInput
                        val itemCount = navigationItems.size.coerceAtLeast(1)
                        val itemWidthPx = size.width.toFloat() / itemCount
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            dragPosition = down.position.x / itemWidthPx
                            var dragging = false
                            var lastIndex = -1
                            try {
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val dx = change.position.x - down.position.x
                                    val dy = change.position.y - down.position.y
                                    if (!dragging && dx * dx + dy * dy > viewConfiguration.touchSlop * viewConfiguration.touchSlop) {
                                        dragging = true
                                    }
                                    if (dragging) {
                                        val latest = latestItems.value
                                        val index = (change.position.x / itemWidthPx).toInt().coerceIn(0, latest.lastIndex)
                                        dragPosition = (change.position.x / itemWidthPx).coerceIn(0f, latest.lastIndex.toFloat())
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
                                dragPosition = -1f
                            }
                        }
                    },
            ) {
                val itemCount = navigationItems.size.coerceAtLeast(1)
                val itemWidth = maxWidth / itemCount
                if (liquid) {
                    if (!largeText) {
                        val lensOffset by animateDpAsState(
                            targetValue = itemWidth * selectedIndex,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                            label = "liquidLensOffset",
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = lensOffset)
                                .align(Alignment.CenterStart)
                                .width(itemWidth)
                                .height(capsuleHeight)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            selectedColor.copy(alpha = 0.30f),
                                            selectedColor.copy(alpha = 0.12f),
                                            Color.White.copy(alpha = 0.06f),
                                        ),
                                    ),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(28.dp)),
                        )
                    }
                    LiquidGlassOverlay(Modifier.matchParentSize(), selectedColor)
                } else {
                    GlassHighlight(Modifier.matchParentSize())
                }
                Row(Modifier.fillMaxSize()) {
                    navigationItems.forEachIndexed { index, screen ->
                        val tabLabel = stringResource(screen.titleId)
                        val isSelected = remember(currentRoute, screen.route) {
                            isRouteSelected(currentRoute, screen.route, navigationItems)
                        }
                        val iconRes = if (isSelected) screen.iconIdActive else screen.iconIdInactive
                        val distanceFromFinger = if (dragPosition < 0f) 2f else kotlin.math.abs(index - dragPosition)
                        val scale by animateFloatAsState(
                            targetValue = if (fluidInteraction && !liquid) {
                                1f + 0.20f * (1f - distanceFromFinger.coerceIn(0f, 1f))
                            } else if (isSelected) {
                                1.08f
                            } else {
                                1f
                            },
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                            label = "capsuleTabScale$index",
                        )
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
                                            if (isHomeHoldItem) onHomeLongHold.invoke() else onSearchLongClick?.invoke()
                                        }
                                        is PressInteraction.Release -> {
                                            if (!isLongClick) {
                                                if (!isSelected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onItemClick(screen, isSelected)
                                            }
                                        }
                                        is PressInteraction.Cancel -> isLongClick = false
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    if (!isSearchItem && !isHomeHoldItem) {
                                        if (!isSelected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onItemClick(screen, isSelected)
                                    }
                                }
                                .semantics {
                                    contentDescription = tabLabel
                                    role = Role.Tab
                                    selected = isSelected
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(if (liquid) 23.dp else 24.dp),
                                    tint = if (isSelected) selectedColor else contentColor.copy(alpha = if (liquid) 0.86f else 0.72f),
                                )
                                if (labelAlpha > 0.01f) {
                                    Text(
                                        text = tabLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                                        color = if (isSelected) selectedColor else contentColor.copy(alpha = 0.78f),
                                        modifier = Modifier
                                            .graphicsLayer { alpha = labelAlpha }
                                            .padding(horizontal = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(menuSize)
                    .shadow(if (liquid) 22.dp else 18.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(
                        if (liquid) {
                            Brush.verticalGradient(
                                listOf(
                                    scheme.surface.copy(alpha = 0.90f),
                                    scheme.surfaceVariant.copy(alpha = 0.95f),
                                    containerColor,
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    (if (pureBlack) Color(0xFF101010) else scheme.surface).copy(alpha = 0.96f),
                                    containerColor,
                                ),
                            )
                        },
                    )
                    .border(1.dp, outline, CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMenuClick()
                    }
                    .semantics { contentDescription = "Menu" },
                contentAlignment = Alignment.Center,
            ) {
                if (liquid) {
                    LiquidGlassOverlay(Modifier.matchParentSize(), selectedColor, circle = true)
                } else {
                    GlassHighlight(Modifier.matchParentSize())
                }
                Canvas(Modifier.size(24.dp).graphicsLayer { rotationZ = menuProgress * 90f }) {
                    val lineWidth = 2.2.dp.toPx()
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val halfLength = 8.dp.toPx()
                    val gap = 6.dp.toPx()
                    val progress = menuProgress
                    drawLine(contentColor, Offset(centerX - halfLength, centerY - gap), Offset(centerX + halfLength, centerY - gap + 2f * gap * progress), lineWidth, cap = StrokeCap.Round)
                    drawLine(contentColor, Offset(centerX - halfLength, centerY + gap), Offset(centerX + halfLength, centerY + gap - 2f * gap * progress), lineWidth, cap = StrokeCap.Round)
                    drawLine(contentColor.copy(alpha = 1f - progress), Offset(centerX - halfLength, centerY), Offset(centerX + halfLength, centerY), lineWidth, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** Soft refractive rim, top specular line and accent bloom for the Liquid Glass dock. */
@Composable
private fun LiquidGlassOverlay(
    modifier: Modifier = Modifier,
    accent: Color,
    circle: Boolean = false,
) {
    val highlight = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val radius = if (circle) size.minDimension / 2f else 28.dp.toPx()
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent,
                ),
            ),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(
                width = (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                height = (size.height - 2.dp.toPx()).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(radius),
            style = Stroke(width = 1.dp.toPx()),
        )
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), highlight.copy(alpha = 0.30f), Color.Transparent),
            ),
            start = Offset(size.width * 0.14f, 2.dp.toPx()),
            end = Offset(size.width * 0.86f, 2.dp.toPx()),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.18f),
                radius = size.width * 0.42f,
            ),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.82f, size.height * 0.18f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.85f),
                radius = size.width * 0.36f,
            ),
            radius = size.width * 0.36f,
            center = Offset(size.width * 0.18f, size.height * 0.85f),
        )
    }
}
