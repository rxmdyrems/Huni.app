package com.metrolist.music.ui.screens

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.component.HuniExpression
import com.metrolist.music.ui.component.HuniMascot
import kotlinx.coroutines.delay

@Composable
fun rememberSystemAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) { systemAnimationsEnabled(context) }
}

private fun systemAnimationsEnabled(context: Context): Boolean {
    val animatorScale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    val transitionScale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        1f,
    )
    val systemAllowsAnimations = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()
    return systemAllowsAnimations && animatorScale > 0f && transitionScale > 0f
}

private val SetupExpressions = listOf(
    HuniExpression.CURIOUS,
    HuniExpression.HAPPY,
    HuniExpression.SINGING,
)

/** Plain setup screen shown after onboarding: one pulsing mascot and one short line. */
@Composable
fun FirstRunSetupContent(
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var expressionIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (true) {
            delay(900)
            expressionIndex = (expressionIndex + 1) % SetupExpressions.size
        }
    }
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HuniMascot(
            expression = SetupExpressions[expressionIndex],
            size = 128.dp,
            pulse = animationsEnabled,
            reactToPlayback = false,
            idleSleep = false,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.onboarding_setup_message),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
