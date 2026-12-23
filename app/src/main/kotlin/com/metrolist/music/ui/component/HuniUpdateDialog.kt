/**
 * Huni update dialog: version details, readable release summary, key features,
 * fixes, and actions to view the changelog or install the update.
 */
package com.metrolist.music.ui.component

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.metrolist.music.R
import com.metrolist.music.utils.ReleaseSummary

@Composable
fun HuniUpdateDialog(
    summary: ReleaseSummary,
    currentVersionName: String,
    isKmp: Boolean,
    onDismiss: () -> Unit,
    onViewChangelog: () -> Unit,
    onUpdate: () -> Unit,
) {
    HuniModalDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = LocalHuniModalMaxHeight.current)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HuniMascot(
                    expression = if (isKmp) HuniExpression.CURIOUS else HuniExpression.SINGING,
                    size = 96.dp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        if (isKmp) R.string.kmp_upgrade_title else R.string.update_dialog_available,
                        summary.versionName,
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HuniPill(text = stringResource(R.string.update_dialog_new, summary.versionName))
                    HuniPill(
                        text = stringResource(R.string.update_dialog_current, currentVersionName),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    )
                }
                if (isKmp) {
                    Text(
                        text = stringResource(R.string.kmp_upgrade_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (summary.title.isNotBlank()) {
                        Text(
                            text = summary.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        text = summary.summary.ifBlank {
                            stringResource(R.string.update_dialog_fallback_summary, summary.versionName)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (summary.highlights.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        UpdateSectionTitle(stringResource(R.string.update_dialog_whats_new))
                        updateBullets(summary.highlights)
                    }
                    if (summary.fixes.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        UpdateSectionTitle(stringResource(R.string.update_dialog_fixes))
                        updateBullets(summary.fixes)
                    }
                }
                Spacer(Modifier.height(16.dp))
                HuniPrimaryButton(
                    text = stringResource(if (isKmp) R.string.kmp_upgrade_action else R.string.update_dialog_update_now),
                    onClick = onUpdate,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HuniSecondaryButton(
                        text = stringResource(R.string.view_changelog),
                        onClick = onViewChangelog,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 52.dp),
                    ) {
                        Text(
                            text = stringResource(if (isKmp) R.string.kmp_upgrade_later else R.string.update_dialog_not_now),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun updateBullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
