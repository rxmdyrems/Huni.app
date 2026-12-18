/**
 * Huni brand components: mascot, wordmark, cards, buttons, and state placeholders.
 * Part of the v0.9.23 visual redesign.
 */
package com.metrolist.music.ui.component

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.R
import com.metrolist.music.ui.theme.HuniBrandColors
import com.metrolist.music.ui.theme.huniRounded

/**
 * The Huni bird mascot expressions. Use them contextually:
 * happy for success, curious for discovery, singing for playback,
 * sleeping for idle/empty, surprised for new finds, concerned for errors.
 */
enum class HuniExpression(@DrawableRes val res: Int) {
    HAPPY(R.drawable.huni_mascot_happy),
    CURIOUS(R.drawable.huni_mascot_curious),
    SINGING(R.drawable.huni_mascot_singing),
    SLEEPING(R.drawable.huni_mascot_sleeping),
    SURPRISED(R.drawable.huni_mascot_surprised),
    CONCERNED(R.drawable.huni_mascot_concerned),
}

@Composable
fun HuniMascot(
    expression: HuniExpression,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(expression.res),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

/** Rounded "Huni" wordmark with the orange music note accent. */
@Composable
fun HuniWordmark(
    modifier: Modifier = Modifier,
    text: String = "Huni",
    color: Color = MaterialTheme.colorScheme.onSurface,
    noteColor: Color = MaterialTheme.colorScheme.primary,
    fontSize: Int = 30,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = huniRounded,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = fontSize.sp,
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(3.dp))
        Icon(
            painter = painterResource(R.drawable.music_note),
            contentDescription = null,
            tint = noteColor,
            modifier = Modifier.size((fontSize * 0.62f).dp),
        )
    }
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
            HuniMascot(expression = expression, size = 104.dp)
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
        HuniMascot(expression = HuniExpression.CONCERNED, size = 128.dp)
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
    @Composable get() = MaterialTheme.typography.headlineSmall.copy(fontFamily = huniRounded)
