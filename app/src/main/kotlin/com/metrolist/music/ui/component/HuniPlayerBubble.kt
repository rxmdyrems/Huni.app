package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.screens.rememberSystemAnimationsEnabled
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Short, varied lines Huni can say in the expanded player. */
private val PlayerBubbleLines = listOf(
    "La la la~",
    "Nice pick!",
    "Good vibes only",
    "This one is a bop",
    "Sing along?",
    "Feeling this beat",
    "Cozy tunes",
    "Sweet melody",
    "I like this one",
    "Oops, repeat soon?",
    "Music o'clock",
    "Little bop break",
    "Hear that bass?",
    "Smooth, very smooth",
)

private const val BUBBLE_FIRST_DELAY_MS = 3_000L
private const val BUBBLE_VISIBLE_MS = 4_000L
private const val BUBBLE_COOLDOWN_MS = 180_000L
private const val BUBBLE_COOLDOWN_JITTER_MS = 90_000L

/**
 * Occasional chat bubble that sits above the player mascot. It has no click handler, so it never
 * blocks controls, and it stops on pause or when the user turns bubbles off in Settings.
 */
@Composable
fun HuniPlayerChatBubble(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = rememberSystemAnimationsEnabled()
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            message = null
            return@LaunchedEffect
        }
        var cursor = Random.nextInt(PlayerBubbleLines.size)
        while (true) {
            delay(BUBBLE_FIRST_DELAY_MS)
            val line = PlayerBubbleLines[cursor % PlayerBubbleLines.size]
            cursor += 1 + Random.nextInt(PlayerBubbleLines.size - 1)
            message = line
            delay(BUBBLE_VISIBLE_MS)
            message = null
            delay(BUBBLE_COOLDOWN_MS + Random.nextLong(BUBBLE_COOLDOWN_JITTER_MS))
        }
    }

    val current = message
    if (animationsEnabled) {
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = modifier,
        ) {
            key(current) { BubbleContent(current.orEmpty()) }
        }
    } else {
        if (current != null) {
            BubbleContent(current, modifier)
        }
    }
}

@Composable
private fun BubbleContent(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .widthIn(max = 168.dp)
            .semantics { contentDescription = "Huni says: $text" },
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
        color = Color(0xFFFFF4E6),
        contentColor = Color(0xFF241B2F),
        shadowElevation = 3.dp,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            maxLines = 2,
        )
    }
}
