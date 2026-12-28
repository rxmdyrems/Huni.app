package com.metrolist.music.reader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.metrolist.music.R
import eu.kanade.tachiyomi.source.model.SManga

/** Turns a source-relative page path into a full URL. */
fun resolveReaderUrl(baseUrl: String?, path: String?): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("http://") || path.startsWith("https://")) return path
    val base = baseUrl?.trim().orEmpty().trimEnd('/')
    if (base.isBlank()) return null
    return if (path.startsWith("/")) base + path else "$base/$path"
}

fun splitReaderGenres(raw: String?): List<String> =
    raw.orEmpty()
        .split(',', ';', '/', '|')
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinctBy(String::lowercase)

fun collectReaderGenres(mangas: List<SManga>): List<String> =
    mangas.flatMap { splitReaderGenres(it.genre) }
        .distinctBy(String::lowercase)
        .sortedBy(String::lowercase)

fun filterReaderMangas(mangas: List<SManga>, genre: String?): List<SManga> {
    if (genre.isNullOrBlank()) return mangas
    return mangas.filter { manga ->
        splitReaderGenres(manga.genre).any { it.equals(genre, ignoreCase = true) }
    }
}

fun readerLanguageName(code: String?): String {
    if (code.isNullOrBlank()) return ""
    return com.metrolist.music.constants.LanguageCodeToName[code]
        ?: com.metrolist.music.constants.LanguageCodeToName[code.lowercase()]
        ?: code.uppercase()
}

fun readerStatusLabel(status: Int): String = when (status) {
    1 -> "Ongoing"
    2 -> "Completed"
    3 -> "Licensed"
    4 -> "Publishing finished"
    5 -> "Cancelled"
    6 -> "On hiatus"
    else -> "Unknown"
}

fun plainReaderText(raw: String?): String =
    raw.orEmpty()
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]*>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .trim()

fun sourceLogoUrl(baseUrl: String?): String? {
    val base = baseUrl?.trim().orEmpty()
    if (base.isEmpty()) return null
    val uri = runCatching { java.net.URI(base) }.getOrNull() ?: return null
    val scheme = uri.scheme ?: return null
    val host = uri.host ?: return null
    if (host.isBlank()) return null
    return "$scheme://$host/favicon.ico"
}

/**
 * Lazily loaded, Coil-cached cover. Remote covers use the source Referer header.
 * A local file path works without one. Loading and error states never leave a blank tile.
 */
@Composable
fun ReaderCover(
    url: String?,
    referer: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    title: String = "",
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    var imageState by remember(url) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val request = remember(url, referer) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(true)
            .apply {
                if (!referer.isNullOrBlank() && (url?.startsWith("http://") == true || url?.startsWith("https://") == true)) {
                    httpHeaders(NetworkHeaders.Builder().set("Referer", referer).build())
                }
            }
            .build()
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (imageState is AsyncImagePainter.State.Loading || imageState is AsyncImagePainter.State.Empty) {
            Icon(
                painter = painterResource(R.drawable.insert_photo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp),
            )
        }
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = request,
                contentDescription = if (title.isBlank()) null else "$title cover",
                contentScale = contentScale,
                onState = { imageState = it },
                modifier = Modifier.matchParentSize(),
            )
        }
        if (imageState is AsyncImagePainter.State.Error) {
            Box(
                modifier = Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.insert_photo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun ReaderLoadingState(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ReaderErrorState(
    title: String,
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Spacer(Modifier.height(14.dp))
            Button(onClick = onRetry) {
                Icon(painterResource(R.drawable.refresh), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Retry")
            }
        }
    }
}

@Composable
fun ReaderOfflineBanner(
    offline: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!offline) return
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(R.drawable.offline), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = "You're offline. Connect to the internet to load online sources.",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
