package com.metrolist.music.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.R

@Composable
fun HuniScreenTitle(text: String, modifier: Modifier = Modifier) {
    var fontSize by remember(text) { mutableIntStateOf(22) }
    Text(
        text = text,
        modifier = modifier.padding(end = 16.dp),
        style = MaterialTheme.typography.titleLarge.copy(fontSize = fontSize.sp),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth && fontSize > 16) fontSize -= 1
        },
    )
}

@Composable
fun HuniWordmark(greeting: String, name: String) {
    Column {
        Image(
            painter = painterResource(R.drawable.huni_wordmark),
            contentDescription = "Huni",
            modifier = Modifier
                .height(26.dp)
                .aspectRatio(2172f / 724f),
            contentScale = ContentScale.Fit,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GreetingLine(text = "$greeting, ", color = MaterialTheme.colorScheme.onSurfaceVariant)
            GreetingLine(
                text = name,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Single-line greeting text that shrinks just enough to avoid clipping or overlap. */
@Composable
private fun GreetingLine(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    var fontSize by remember(text) { mutableIntStateOf(13) }
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.2f).sp,
        ),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth && fontSize > 8) fontSize -= 1
        },
    )
}
