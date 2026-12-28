package com.metrolist.music.reader.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.metrolist.music.R
import com.metrolist.music.reader.db.ReaderChapterEntity
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.flow.flowOf
import kotlin.math.floor

@Composable
internal fun SourceLogo(
    url: String?,
    fallbackUrl: String?,
    name: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val resolved = url?.takeIf(String::isNotBlank) ?: sourceLogoUrl(fallbackUrl)
    var imageState by remember(resolved) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val fallback = name.trim().take(1).uppercase().ifBlank { "S" }
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (imageState is AsyncImagePainter.State.Error || imageState is AsyncImagePainter.State.Loading || imageState is AsyncImagePainter.State.Empty) {
            Text(
                fallback,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!resolved.isNullOrBlank()) {
            AsyncImage(
                model = resolved,
                contentDescription = "$name logo",
                contentScale = ContentScale.Crop,
                onState = { imageState = it },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun SourceTag(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SourceGenreChips(
    genres: List<String>,
    selectedGenre: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (genres.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selectedGenre == null,
            onClick = { onSelect(null) },
            label = { Text("All", maxLines = 1) },
        )
        genres.forEach { genre ->
            FilterChip(
                selected = genre.equals(selectedGenre, ignoreCase = true),
                onClick = { onSelect(genre) },
                label = { Text(genre, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun SourceMangaTile(
    manga: SManga,
    referer: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderCover(
            url = manga.thumbnail_url,
            referer = referer,
            title = manga.title,
            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
            shape = RoundedCornerShape(14.dp),
        )
        Text(
            manga.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        manga.author?.takeIf(String::isNotBlank)?.let { author ->
            Text(
                author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SourceSectionHeader(
    title: String,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = onSeeAll, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            Text("See all", maxLines = 1)
            Spacer(Modifier.width(2.dp))
            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SourceRowLoader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().height(160.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
    }
}

@Composable
private fun SourceSectionError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)) {
            Icon(painterResource(R.drawable.refresh), contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Retry")
        }
    }
}

/**
 * Source page: logo and tags, filter, search, then Popular and Latest rows with See all.
 * Search, a genre filter, or See all opens the same 3-column cover grid.
 */
@Composable
fun ReaderSourcePage(
    state: ReaderExtensionState,
    viewModel: ReaderExtensionsViewModel,
    onBack: () -> Unit,
    onOpenManga: (SManga) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val sourceName = state.selectedSourceName ?: "Source"
    val extensionName = state.selectedExtensionName.orEmpty()
    val referer = state.sourceReferer
    val inResults = state.showAll || state.listKind == ReaderSourceListKind.SEARCH

    val allItems = remember(
        state.listKind,
        state.popularMangas,
        state.latestMangas,
        state.searchMangas,
        state.selectedGenre,
    ) {
        when {
            state.listKind == ReaderSourceListKind.SEARCH -> state.searchMangas
            state.selectedGenre != null -> (state.popularMangas + state.latestMangas).distinctBy { it.url }
            state.listKind == ReaderSourceListKind.LATEST -> state.latestMangas
            else -> state.popularMangas
        }
    }
    val visibleItems = remember(allItems, state.selectedGenre) {
        filterReaderMangas(allItems, state.selectedGenre)
    }
    val genres = remember(state.popularMangas, state.latestMangas) {
        collectReaderGenres(state.popularMangas + state.latestMangas)
    }
    val resultsTitle = when {
        state.listKind == ReaderSourceListKind.SEARCH -> "Search results"
        state.selectedGenre != null -> state.selectedGenre
        state.listKind == ReaderSourceListKind.LATEST -> "Latest"
        else -> "Popular"
    }
    val resultsLoading = when (state.listKind) {
        ReaderSourceListKind.SEARCH -> state.searchLoading
        ReaderSourceListKind.LATEST -> state.latestLoading
        ReaderSourceListKind.POPULAR -> state.popularLoading
    }
    val resultsError = when (state.listKind) {
        ReaderSourceListKind.SEARCH -> state.searchError
        ReaderSourceListKind.LATEST -> state.latestError
        ReaderSourceListKind.POPULAR -> state.popularError
    }
    val canLoadMore = when {
        state.listKind == ReaderSourceListKind.SEARCH -> state.searchHasNext
        state.selectedGenre != null -> state.popularHasNext || state.latestHasNext
        state.listKind == ReaderSourceListKind.LATEST -> state.latestHasNext
        else -> state.popularHasNext
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = { if (inResults) viewModel.backToSourceHome() else onBack() }) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = if (inResults) "Back to source" else "Back",
                )
            }
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(50),
                placeholder = { Text("Search $sourceName", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    IconButton(onClick = {
                        viewModel.search()
                        focusManager.clearFocus()
                    }) {
                        Icon(painterResource(R.drawable.search), contentDescription = "Search")
                    }
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            viewModel.clearSearch()
                            focusManager.clearFocus()
                        }) {
                            Icon(painterResource(R.drawable.close), contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    viewModel.search()
                    focusManager.clearFocus()
                }),
            )
        }

        ReaderOfflineBanner(offline = state.offline)

        if (!inResults) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SourceLogo(
                            url = state.selectedExtensionIcon,
                            fallbackUrl = referer,
                            name = sourceName,
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(16.dp),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                sourceName,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (extensionName.isNotBlank()) SourceTag(extensionName)
                                if (state.sources.isNotEmpty()) SourceTag("${state.sources.size} sources")
                                SourceTag("Mihon extension")
                            }
                        }
                    }
                }
                if (genres.isNotEmpty()) {
                    item {
                        SourceGenreChips(
                            genres = genres,
                            selectedGenre = state.selectedGenre,
                            onSelect = viewModel::toggleGenre,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }

                val bothLoading = (state.popularLoading && state.popularMangas.isEmpty()) &&
                    (state.latestLoading && state.latestMangas.isEmpty())
                val bothFailed = state.popularMangas.isEmpty() && state.latestMangas.isEmpty() &&
                    state.popularError != null && state.latestError != null
                if (bothLoading) {
                    item { ReaderLoadingState("Loading source…", Modifier.fillMaxWidth().padding(top = 40.dp)) }
                } else if (bothFailed) {
                    item {
                        ReaderErrorState(
                            title = "Couldn't load this source",
                            message = state.popularError ?: "Check your connection and try again.",
                            onRetry = viewModel::refreshSourceCatalogue,
                            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                        )
                    }
                } else {
                    item { SourceSectionHeader("Popular", onSeeAll = { viewModel.openList(ReaderSourceListKind.POPULAR) }) }
                    item {
                        when {
                            state.popularLoading && state.popularMangas.isEmpty() -> SourceRowLoader()
                            state.popularError != null && state.popularMangas.isEmpty() -> SourceSectionError(
                                message = state.popularError,
                                onRetry = viewModel::refreshSourceCatalogue,
                            )
                            state.popularMangas.isEmpty() -> Text(
                                "No popular titles were returned by this source.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                            else -> LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.popularMangas, key = { it.url }) { manga ->
                                    SourceMangaTile(
                                        manga = manga,
                                        referer = referer,
                                        onClick = { onOpenManga(manga) },
                                        modifier = Modifier.width(112.dp),
                                    )
                                }
                            }
                        }
                    }

                    item { SourceSectionHeader("Latest", onSeeAll = { viewModel.openList(ReaderSourceListKind.LATEST) }) }
                    item {
                        when {
                            state.latestLoading && state.latestMangas.isEmpty() -> SourceRowLoader()
                            state.latestError != null && state.latestMangas.isEmpty() -> SourceSectionError(
                                message = state.latestError,
                                onRetry = viewModel::refreshSourceCatalogue,
                            )
                            state.latestMangas.isEmpty() -> Text(
                                "No latest titles were returned by this source.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                            else -> LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.latestMangas, key = { it.url }) { manga ->
                                    SourceMangaTile(
                                        manga = manga,
                                        referer = referer,
                                        onClick = { onOpenManga(manga) },
                                        modifier = Modifier.width(112.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        resultsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!resultsLoading && visibleItems.isNotEmpty()) {
                        Text(
                            "${visibleItems.size} titles",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (genres.isNotEmpty()) {
                    SourceGenreChips(
                        genres = genres,
                        selectedGenre = state.selectedGenre,
                        onSelect = viewModel::toggleGenre,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                Box(Modifier.fillMaxSize()) {
                    when {
                        resultsLoading && visibleItems.isEmpty() -> ReaderLoadingState(
                            if (state.listKind == ReaderSourceListKind.SEARCH) "Searching…" else "Loading…",
                            Modifier.fillMaxSize(),
                        )
                        resultsError != null && visibleItems.isEmpty() -> ReaderErrorState(
                            title = if (state.listKind == ReaderSourceListKind.SEARCH) "Search failed" else "Couldn't load titles",
                            message = resultsError,
                            onRetry = {
                                when (state.listKind) {
                                    ReaderSourceListKind.SEARCH -> viewModel.search()
                                    else -> viewModel.refreshSourceCatalogue()
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        visibleItems.isEmpty() -> ReaderErrorState(
                            title = if (state.listKind == ReaderSourceListKind.SEARCH) "No results" else "No titles",
                            message = if (state.selectedGenre != null) {
                                "No titles match \"${state.selectedGenre}\". Try another filter."
                            } else {
                                "This source returned no titles. Try another search or check the source."
                            },
                            onRetry = if (state.listKind == ReaderSourceListKind.SEARCH) {
                                { viewModel.search() }
                            } else {
                                { viewModel.refreshSourceCatalogue() }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            gridItems(visibleItems, key = { it.url }) { manga ->
                                SourceMangaTile(
                                    manga = manga,
                                    referer = referer,
                                    onClick = { onOpenManga(manga) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (canLoadMore || resultsLoading) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (resultsLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                        } else {
                                            OutlinedButton(onClick = {
                                                if (state.listKind == ReaderSourceListKind.SEARCH) {
                                                    viewModel.loadMore()
                                                } else if (state.selectedGenre != null) {
                                                    viewModel.loadMoreAll()
                                                } else {
                                                    viewModel.loadMore()
                                                }
                                            }) {
                                                Text("Load more")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderActionItem(
    iconRes: Int,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        ) {
            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatChapterNumber(number: Float): String =
    if (number > 0f && floor(number) == number) number.toInt().toString() else number.toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderDetailsScreen(
    state: ReaderExtensionState,
    viewModel: ReaderExtensionsViewModel,
    readerViewModel: ReaderViewModel,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenChapter: (SChapter) -> Unit,
    openingChapter: Boolean,
) {
    val context = LocalContext.current
    val manga = state.selectedManga ?: return
    val details = state.details ?: manga
    val pkg = state.selectedPackage
    val sourceId = state.selectedSourceId
    val storyId = remember(pkg, sourceId, manga.url) {
        if (pkg != null && sourceId != null) readerStoryId(pkg, sourceId, manga.url) else null
    }
    val booksFlow = remember(storyId) {
        if (storyId != null) readerViewModel.storyBooks(storyId) else flowOf(emptyList())
    }
    val savedBooks by booksFlow.collectAsState(initial = emptyList())
    val storedChaptersFlow = remember(storyId) {
        if (storyId != null) readerViewModel.chapters(storyId) else flowOf(emptyList<ReaderChapterEntity>())
    }
    val storedChapters by storedChaptersFlow.collectAsState(initial = emptyList())
    LaunchedEffect(storyId, state.chapters) {
        if (storyId != null && state.chapters.isNotEmpty()) {
            readerViewModel.saveChapters(storyId, state.chapters)
        }
    }
    val displayChapters = remember(state.chapters, storedChapters) {
        if (state.chapters.isNotEmpty()) {
            state.chapters
        } else {
            storedChapters.map { chapter ->
                SChapter.create().apply {
                    url = chapter.chapterUrl
                    name = chapter.name
                    chapter_number = chapter.chapterNumber
                    scanlator = chapter.scanlator
                }
            }
        }
    }
    val savedByChapterUrl = remember(savedBooks) {
        savedBooks.mapNotNull { book -> book.chapterUrl?.let { it to book } }.toMap()
    }
    val latestBook = remember(savedBooks) { savedBooks.maxByOrNull { it.lastReadAt } }
    var selectedTab by rememberSaveable(manga.url) { mutableStateOf(0) }
    var showSourceSheet by remember { mutableStateOf(false) }

    val coverUrl = details.thumbnail_url?.takeIf(String::isNotBlank) ?: manga.thumbnail_url?.takeIf(String::isNotBlank)
    val genres = remember(details.genre) { splitReaderGenres(details.genre) }
    val webUrl = resolveReaderUrl(state.sourceReferer, manga.url)
    val storyTitle = details.title.takeIf(String::isNotBlank) ?: manga.title
    val sourceName = state.selectedSourceName ?: "Source"
    val extensionName = state.selectedExtensionName.orEmpty()
    val startChapter = state.chapters.lastOrNull()
    val canAct = !state.detailsLoading && !openingChapter && (latestBook != null || startChapter != null)
    val inMyList = storyId != null && storyId in state.myListIds
    val background = MaterialTheme.colorScheme.background

    Box(Modifier.fillMaxSize().background(background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().heightIn(min = 290.dp)) {
                    ReaderCover(
                        url = coverUrl,
                        referer = state.sourceReferer,
                        title = storyTitle,
                        modifier = Modifier.matchParentSize(),
                        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to background.copy(alpha = 0.04f),
                                    0.52f to background.copy(alpha = 0.68f),
                                    1f to background,
                                ),
                            ),
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(46.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_back),
                                contentDescription = "Back",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            storyTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (genres.isNotEmpty()) {
                            Text(
                                genres.take(3).joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.detailsLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    "Loading details…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val book = latestBook
                            if (book != null) {
                                onOpenBook(book.id)
                            } else {
                                startChapter?.let(onOpenChapter)
                            }
                        },
                        enabled = canAct,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) {
                        if (openingChapter) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(painterResource(R.drawable.play), contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                latestBook != null -> "Continue"
                                state.detailsLoading -> "Loading…"
                                else -> "Start"
                            },
                            maxLines = 1,
                        )
                    }
                    if (state.detailsError != null) {
                        ReaderErrorState(
                            title = "Couldn't load details",
                            message = state.detailsError,
                            onRetry = viewModel::retryDetails,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "SOURCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f).clickable {
                                viewModel.loadAvailableSources(force = true)
                                showSourceSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SourceLogo(
                                    url = state.selectedExtensionIcon,
                                    fallbackUrl = state.sourceReferer,
                                    name = sourceName,
                                    modifier = Modifier.size(28.dp),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        sourceName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (extensionName.isNotBlank()) {
                                        Text(
                                            extensionName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Icon(
                                    painter = painterResource(R.drawable.expand_more),
                                    contentDescription = "Change source",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                val currentSource = viewModel.currentAvailableSource()
                                if (currentSource == null) {
                                    Toast.makeText(context, "Source is unavailable.", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.findTitleOnSource(currentSource, storyTitle, wrongTitle = true)
                                }
                            },
                            enabled = !state.detailsLoading,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Wrong title?", maxLines = 1)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    ReaderActionItem(
                        iconRes = if (inMyList) R.drawable.library_add_check else R.drawable.library_add,
                        label = if (inMyList) "In My List" else "My List",
                        active = inMyList,
                        onClick = { viewModel.toggleMyList(details) },
                        modifier = Modifier.weight(1f),
                    )
                    ReaderActionItem(
                        iconRes = R.drawable.share,
                        label = "Share",
                        active = false,
                        onClick = {
                            val shareText = buildString {
                                append(storyTitle)
                                if (webUrl != null) append("\n").append(webUrl)
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Share title"))
                            }.onFailure {
                                Toast.makeText(context, "No app can share this title.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ReaderActionItem(
                        iconRes = R.drawable.language,
                        label = "Web",
                        active = false,
                        onClick = {
                            if (webUrl == null) {
                                Toast.makeText(context, "This source has no web link.", Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
                                }.onFailure {
                                    Toast.makeText(context, "No browser app was found.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    containerColor = Color.Transparent,
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Overview", maxLines = 1) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(if (displayChapters.isNotEmpty()) "Chapters (${displayChapters.size})" else "Chapters", maxLines = 1) },
                    )
                }
            }

            if (selectedTab == 0) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.detailsLoading) {
                            ReaderLoadingState("Loading overview…", Modifier.fillMaxWidth().padding(vertical = 16.dp))
                        } else if (state.details == null && state.detailsError != null) {
                            Text(
                                "Overview is unavailable until the details load.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val overview = plainReaderText(details.description)
                            Text(
                                overview.ifBlank { "No overview is available for this title." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (overview.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DetailMetaRow("Author", details.author?.takeIf(String::isNotBlank) ?: "Unknown")
                            DetailMetaRow("Artist", details.artist?.takeIf(String::isNotBlank) ?: "Unknown")
                            DetailMetaRow("Status", readerStatusLabel(details.status))
                            if (genres.isNotEmpty()) {
                                DetailMetaRow("Genres", genres.joinToString(", "))
                            }
                        }
                    }
                }
            } else {
                if (state.detailsLoading && displayChapters.isEmpty()) {
                    item { ReaderLoadingState("Loading chapters…", Modifier.fillMaxWidth().padding(top = 20.dp)) }
                } else if (state.detailsError != null && displayChapters.isEmpty()) {
                    item {
                        ReaderErrorState(
                            title = "Couldn't load chapters",
                            message = state.detailsError,
                            onRetry = viewModel::retryDetails,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else if (displayChapters.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("No chapters", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "No chapters were returned by this source.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                } else {
                    if (state.chapters.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (!state.offline || state.detailsError != null) {
                                    Text(
                                        if (state.offline) "You're offline. Showing saved chapters." else "Showing saved chapters.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (state.detailsError != null) {
                                    ReaderErrorState(
                                        title = "Couldn't refresh chapters",
                                        message = state.detailsError,
                                        onRetry = viewModel::retryDetails,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    items(displayChapters, key = { it.url }) { chapter ->
                        val savedBook = savedByChapterUrl[chapter.url]
                        val isCurrent = latestBook != null &&
                            (chapter.url == latestBook?.chapterUrl || savedBook?.id == latestBook?.id)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clickable(enabled = !openingChapter) { onOpenChapter(chapter) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        chapter.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    val meta = buildList {
                                        if (chapter.chapter_number > 0f) add("Ch. ${formatChapterNumber(chapter.chapter_number)}")
                                        if (savedBook != null) add("Page ${savedBook.currentPage + 1}")
                                        if (savedBook?.downloadedAt != null) add("Offline")
                                        if (isCurrent) add("Reading now")
                                    }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (openingChapter) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        painter = painterResource(if (savedBook != null || isCurrent) R.drawable.check else R.drawable.arrow_forward),
                                        contentDescription = if (isCurrent) "Current chapter" else if (savedBook != null) "Continue chapter" else "Open chapter",
                                        tint = if (savedBook != null || isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSourceSheet) {
            ReaderSourceSelectSheet(
                state = state,
                viewModel = viewModel,
                onDismiss = { showSourceSheet = false },
                onSelect = { source ->
                    showSourceSheet = false
                    val same = source.packageName == state.selectedPackage && source.source.id == state.selectedSourceId?.toString()
                    if (!same) {
                        viewModel.findTitleOnSource(source, storyTitle, wrongTitle = false)
                    }
                },
            )
        }

        if (state.matchSource != null) {
            ReaderMatchSheet(state = state, viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderSourceSelectSheet(
    state: ReaderExtensionState,
    viewModel: ReaderExtensionsViewModel,
    onDismiss: () -> Unit,
    onSelect: (ReaderAvailableSource) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Choose a source", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Pick where to look for this title.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when {
                state.availableSourcesLoading -> ReaderLoadingState(
                    "Loading installed sources…",
                    Modifier.fillMaxWidth().padding(vertical = 20.dp),
                )
                state.availableSources.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "No reader sources are installed. Add an extension from Browse sources first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = { viewModel.loadAvailableSources(force = true) }) {
                        Text("Refresh")
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(state.availableSources, key = { "${it.packageName}:${it.source.id}" }) { source ->
                        val current = source.packageName == state.selectedPackage && source.source.id == state.selectedSourceId?.toString()
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(source) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SourceLogo(
                                    url = source.iconUrl,
                                    fallbackUrl = source.source.baseUrl,
                                    name = source.source.name,
                                    modifier = Modifier.size(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        source.source.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (current) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    val subtitle = listOf(source.extensionName, readerLanguageName(source.source.lang))
                                        .filter(String::isNotBlank)
                                        .joinToString(" · ")
                                    Text(
                                        subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (current) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (current) {
                                    Icon(
                                        painter = painterResource(R.drawable.check),
                                        contentDescription = "Current source",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderMatchSheet(
    state: ReaderExtensionState,
    viewModel: ReaderExtensionsViewModel,
) {
    val match = state.matchSource ?: return
    val runSearch = { viewModel.findTitleOnSource(match, state.matchQuery, state.matchWrongTitle) }
    ModalBottomSheet(
        onDismissRequest = viewModel::dismissMatch,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (state.matchWrongTitle) "Wrong title?" else "Match on ${match.source.name}",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                if (state.matchWrongTitle) {
                    "Search ${match.source.name} and pick the right title."
                } else {
                    "Searching ${match.extensionName} for \"${state.matchQuery}\"."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.matchQuery,
                    onValueChange = viewModel::setMatchQuery,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Title") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                )
                Button(
                    onClick = runSearch,
                    enabled = state.matchQuery.isNotBlank() && !state.matchLoading,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("Search", maxLines = 1)
                }
            }
            when {
                state.matchLoading -> ReaderLoadingState("Searching…", Modifier.fillMaxWidth().padding(vertical = 20.dp))
                state.matchError != null && state.matchResults.isEmpty() -> ReaderErrorState(
                    title = "No match yet",
                    message = state.matchError,
                    onRetry = runSearch,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.matchResults.isEmpty() -> ReaderErrorState(
                    title = "No results",
                    message = "Search again with a shorter title.",
                    modifier = Modifier.fillMaxWidth(),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(state.matchResults, key = { it.url }) { result ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.applyMatch(result) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ReaderCover(
                                    url = result.thumbnail_url,
                                    referer = match.source.baseUrl,
                                    title = result.title,
                                    modifier = Modifier.width(48.dp).height(68.dp),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        result.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    result.author?.takeIf(String::isNotBlank)?.let { author ->
                                        Text(
                                            author,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
