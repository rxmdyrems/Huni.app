package com.metrolist.music.reader.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.ReaderAutoAdvanceKey
import com.metrolist.music.constants.ReaderBackgroundKey
import com.metrolist.music.constants.ReaderFullscreenKey
import com.metrolist.music.constants.ReaderKeepScreenOnKey
import com.metrolist.music.constants.ReaderLibraryLayoutKey
import com.metrolist.music.constants.ReaderReadingModeKey
import com.metrolist.music.constants.ReaderScaleModeKey
import com.metrolist.music.reader.db.ReaderBookEntity
import com.metrolist.music.reader.db.ReaderChapterEntity
import com.metrolist.music.reader.db.ReaderPageEntity
import com.metrolist.music.ui.component.HuniBuddy
import com.metrolist.music.ui.component.HuniExpression
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class ReaderStory(
    val id: String,
    val title: String,
    val resumeBook: ReaderBookEntity,
    val chapters: List<ReaderBookEntity>,
    val coverUrl: String?,
    val lastReadAt: Long,
)

private data class ReaderChapterRow(
    val url: String?,
    val name: String,
    val book: ReaderBookEntity?,
    val isCurrent: Boolean,
)

/**
 * Full chapter rows for a story: the saved source list first, then any local
 * books (imported files or chapters saved before the list was stored).
 */
private fun buildChapterRows(
    stored: List<ReaderChapterEntity>,
    localBooks: List<ReaderBookEntity>,
    currentBook: ReaderBookEntity?,
): List<ReaderChapterRow> {
    val byUrl = localBooks.mapNotNull { book -> book.chapterUrl?.let { it to book } }.toMap()
    val currentUrl = currentBook?.chapterUrl
    return if (stored.isNotEmpty()) {
        stored.map { chapter ->
            val book = byUrl[chapter.chapterUrl]
            ReaderChapterRow(
                url = chapter.chapterUrl,
                name = chapter.name,
                book = book,
                isCurrent = if (currentUrl != null) chapter.chapterUrl == currentUrl else book?.id == currentBook?.id,
            )
        }
    } else {
        localBooks.sortedBy { it.addedAt }.map { book ->
            ReaderChapterRow(
                url = book.chapterUrl,
                name = book.chapterName ?: book.title,
                book = book,
                isCurrent = book.id == currentBook?.id,
            )
        }
    }
}

private val ReaderImportMimeTypes = arrayOf("application/zip", "application/x-cbz", "image/*")

@Composable
fun ReaderLibraryScreen(navController: NavController, viewModel: ReaderViewModel = hiltViewModel()) {
    val books by viewModel.books.collectAsState()
    val online by viewModel.isOnline.collectAsState()
    var chapterStory by remember { mutableStateOf<ReaderStory?>(null) }
    var libraryLayout by rememberEnumPreference(ReaderLibraryLayoutKey, ReaderLibraryLayout.BLOCKS)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.importUris(uris)
    }
    val importFiles = { launcher.launch(ReaderImportMimeTypes) }
    val browseSources = { navController.navigate("reader/extensions") }
    val stories = remember(books) {
        books.groupBy { it.storyId ?: it.id }.values.map { chapters ->
            val ordered = chapters.sortedByDescending { if (it.lastReadAt > 0L) it.lastReadAt else it.addedAt }
            val latest = ordered.first()
            ReaderStory(
                id = latest.storyId ?: latest.id,
                title = latest.storyTitle?.takeIf(String::isNotBlank) ?: latest.title.substringBefore(" — "),
                resumeBook = latest,
                chapters = ordered,
                coverUrl = ordered.mapNotNull { it.coverUrl }.firstOrNull(),
                lastReadAt = latest.lastReadAt.takeIf { it > 0L } ?: latest.addedAt,
            )
        }.sortedByDescending { it.lastReadAt }
    }
    val continueStory = remember(stories) { stories.maxByOrNull { it.lastReadAt } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Top + WindowInsetsSides.Bottom,
                ),
            ),
    ) {
        if (stories.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Your stories",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Pick up where you left off, or add a story to your library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
                ReaderOfflineBanner(offline = !online, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(20.dp))
                HuniBuddy(
                    expression = HuniExpression.HAPPY,
                    size = 148.dp,
                    contentDescription = "Huni reading buddy",
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Start your library",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Import comic files or browse your installed sources.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
                )
                Button(
                    onClick = importFiles,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(painterResource(R.drawable.library_add), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import files", maxLines = 1)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = browseSources,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(painterResource(R.drawable.language), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Browse sources", maxLines = 1)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = if (libraryLayout == ReaderLibraryLayout.BLOCKS) GridCells.Fixed(3) else GridCells.Fixed(1),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Your stories", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Pick up where you left off.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                IconButton(
                                    onClick = {
                                        libraryLayout = if (libraryLayout == ReaderLibraryLayout.BLOCKS) {
                                            ReaderLibraryLayout.BIG_TYPE
                                        } else {
                                            ReaderLibraryLayout.BLOCKS
                                        }
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (libraryLayout == ReaderLibraryLayout.BLOCKS) R.drawable.list else R.drawable.grid_view,
                                        ),
                                        contentDescription = if (libraryLayout == ReaderLibraryLayout.BLOCKS) {
                                            "Switch to list"
                                        } else {
                                            "Switch to cover grid"
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        ReaderOfflineBanner(offline = !online, modifier = Modifier.padding(top = 6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = importFiles,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(painterResource(R.drawable.library_add), contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import files", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = browseSources,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(painterResource(R.drawable.language), contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sources", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                continueStory?.let { story ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ContinueReadingHero(
                            story = story,
                            viewModel = viewModel,
                            onResume = { navController.navigate("reader/${story.resumeBook.id}") },
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Library", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            "${stories.size} ${if (stories.size == 1) "story" else "stories"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (libraryLayout == ReaderLibraryLayout.BLOCKS) {
                    gridItems(stories, key = { it.id }) { story ->
                        ReaderStoryTile(
                            story = story,
                            viewModel = viewModel,
                            onOpen = { chapterStory = story },
                        )
                    }
                } else {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            stories.forEach { story ->
                                key(story.id) {
                                    ReaderStoryRow(
                                        story = story,
                                        viewModel = viewModel,
                                        onOpen = { chapterStory = story },
                                        onDelete = { viewModel.deleteStory(story.chapters) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    chapterStory?.let { story ->
        ReaderStorySheet(
            story = story,
            viewModel = viewModel,
            onDismiss = { chapterStory = null },
            onOpenBook = { bookId ->
                chapterStory = null
                navController.navigate("reader/$bookId")
            },
            onDelete = {
                chapterStory = null
                viewModel.deleteStory(story.chapters)
            },
        )
    }
}

@Composable
private fun ContinueReadingHero(
    story: ReaderStory,
    viewModel: ReaderViewModel,
    onResume: () -> Unit,
) {
    val pageCount by viewModel.pageCount(story.resumeBook.id).collectAsState(initial = 0)
    val current = story.resumeBook.currentPage
    val total = maxOf(pageCount, current + 1)
    val progress = if (total > 0) ((current + 1).toFloat() / total).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onResume),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ReaderCover(
                    url = story.coverUrl,
                    referer = story.resumeBook.referer,
                    title = story.title,
                    modifier = Modifier.width(96.dp).height(138.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "CONTINUE READING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        story.title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        story.resumeBook.chapterName ?: story.resumeBook.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    )
                    Text(
                        buildString {
                            append("Page ${current + 1} of $total")
                            if (story.resumeBook.downloadedAt != null) append(" · Offline")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(painterResource(R.drawable.play), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Resume", maxLines = 1)
            }
        }
    }
}

@Composable
private fun ReaderStoryTile(
    story: ReaderStory,
    viewModel: ReaderViewModel,
    onOpen: () -> Unit,
) {
    val pageCount by viewModel.pageCount(story.resumeBook.id).collectAsState(initial = 0)
    val current = story.resumeBook.currentPage
    val total = maxOf(pageCount, current + 1)
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box {
            ReaderCover(
                url = story.coverUrl,
                referer = story.resumeBook.referer,
                title = story.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
                shape = RoundedCornerShape(14.dp),
            )
            if (story.resumeBook.downloadedAt != null) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        "Offline",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
            }
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    "${current + 1}/$total",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
        Text(
            story.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            story.resumeBook.chapterName ?: "Page ${current + 1}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReaderStoryRow(
    story: ReaderStory,
    viewModel: ReaderViewModel,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val pageCount by viewModel.pageCount(story.resumeBook.id).collectAsState(initial = 0)
    val current = story.resumeBook.currentPage
    val total = maxOf(pageCount, current + 1)
    val progress = if (total > 0) ((current + 1).toFloat() / total).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReaderCover(
                url = story.coverUrl,
                referer = story.resumeBook.referer,
                title = story.title,
                modifier = Modifier.width(64.dp).height(92.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    story.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    story.resumeBook.chapterName ?: story.resumeBook.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                )
                Text(
                    "Page ${current + 1} of $total · ${story.chapters.size} ${if (story.chapters.size == 1) "chapter" else "chapters"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = "Remove story",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderStorySheet(
    story: ReaderStory,
    viewModel: ReaderViewModel,
    onDismiss: () -> Unit,
    onOpenBook: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val storyId = story.resumeBook.storyId
    val online by viewModel.isOnline.collectAsState()
    val chaptersFlow = remember(storyId) {
        if (storyId != null) viewModel.chapters(storyId) else flowOf(emptyList())
    }
    val storedChapters by chaptersFlow.collectAsState(initial = emptyList())
    var loading by remember(story.id) { mutableStateOf(false) }
    var error by remember(story.id) { mutableStateOf<String?>(null) }
    var refreshNonce by remember(story.id) { mutableIntStateOf(0) }
    var fetchedCount by remember(story.id) { mutableStateOf<Int?>(null) }
    var fetchedNames by remember(story.id) { mutableStateOf<List<String>>(emptyList()) }
    var openingUrl by remember(story.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(story.id, storyId, refreshNonce, online) {
        if (storyId == null || !online) return@LaunchedEffect
        loading = true
        error = null
        try {
            val fetched = viewModel.refreshChapters(story.resumeBook.id)
            fetchedCount = fetched.size
            fetchedNames = fetched.take(3).map { it.name }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            error = e.message?.takeIf(String::isNotBlank)
                ?: "Couldn't refresh chapters. Check the connection and try again."
        } finally {
            loading = false
        }
    }

    val rows = remember(storedChapters, story.chapters, story.resumeBook) {
        buildChapterRows(storedChapters, story.chapters, story.resumeBook)
    }
    val openChapter: (ReaderChapterRow) -> Unit = { row ->
        val saved = row.book
        if (saved != null) {
            scope.launch {
                viewModel.touchLastRead(saved.id)
                onOpenBook(saved.id)
            }
        } else if (row.url != null && storyId != null && openingUrl == null) {
            openingUrl = row.url
            scope.launch {
                try {
                    val opened = viewModel.openChapter(story.resumeBook.id, row.url)
                    if (opened != null) {
                        onOpenBook(opened)
                    } else {
                        error = "This chapter is no longer in the source's chapter list."
                    }
                } catch (e: Exception) {
                    error = e.message?.takeIf(String::isNotBlank)
                        ?: "Couldn't open this chapter. Check the connection and try again."
                } finally {
                    openingUrl = null
                }
            }
        }
    }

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
            Text(story.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    rows.isNotEmpty() -> "${rows.size} ${if (rows.size == 1) "chapter" else "chapters"}"
                    loading -> "Loading chapters…"
                    else -> "No chapters yet"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { onOpenBook(story.resumeBook.id) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(painterResource(R.drawable.play), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Resume reading")
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            if (!online) {
                ReaderOfflineBanner(offline = true, modifier = Modifier.fillMaxWidth())
            }
            if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Updating chapters…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            error?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Couldn't refresh chapters", style = MaterialTheme.typography.titleSmall)
                            Text(message, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        if (online && storyId != null) {
                            TextButton(onClick = { refreshNonce++ }) { Text("Retry") }
                        }
                    }
                }
            }
            fetchedCount?.takeIf { it == 1 }?.let {
                Text(
                    "Source returned 1 chapter: ${fetchedNames.joinToString()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(rows, key = { index, row -> row.url ?: "local-$index" }) { _, chapter ->
                    val selected = chapter.isCurrent
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { openChapter(chapter) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    chapter.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    buildString {
                                        chapter.book?.let { append("Page ${it.currentPage + 1}") }
                                        if (chapter.book?.downloadedAt != null) {
                                            if (isNotEmpty()) append(" · ")
                                            append("Available offline")
                                        }
                                        if (selected) {
                                            if (isNotEmpty()) append(" · ")
                                            append("Last read")
                                        }
                                    }.ifBlank { if (chapter.url != null) "Not opened yet" else "" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            when {
                                openingUrl != null && openingUrl == chapter.url -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                selected -> Icon(
                                    painter = painterResource(R.drawable.check),
                                    contentDescription = "Current chapter",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                else -> Icon(
                                    painter = painterResource(R.drawable.arrow_forward),
                                    contentDescription = "Open chapter",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
            TextButton(
                onClick = onDelete,
                modifier = Modifier.align(Alignment.Start),
            ) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Remove from library", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(bookId: String, navController: NavController, viewModel: ReaderViewModel = hiltViewModel()) {
    val book by viewModel.book(bookId).collectAsState(initial = null)
    val pages by viewModel.pages(bookId).collectAsState(initial = emptyList())
    val online by viewModel.isOnline.collectAsState()
    var readingMode by rememberEnumPreference(ReaderReadingModeKey, ReaderReadingMode.RIGHT_TO_LEFT)
    var scaleMode by rememberEnumPreference(ReaderScaleModeKey, ReaderScaleMode.FIT_SCREEN)
    var pageBackground by rememberEnumPreference(ReaderBackgroundKey, ReaderBackground.BLACK)
    var fullscreen by rememberPreference(ReaderFullscreenKey, false)
    var keepScreenOn by rememberPreference(ReaderKeepScreenOnKey, false)
    var autoAdvance by rememberPreference(ReaderAutoAdvanceKey, false)
    var showControls by rememberSaveable(bookId) { mutableStateOf(true) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showChapters by rememberSaveable { mutableStateOf(false) }
    var currentPage by remember(bookId) { mutableIntStateOf(0) }
    var pageInitialized by remember(bookId) { mutableStateOf(false) }
    var chapterActionRunning by remember(bookId) { mutableStateOf(false) }
    var downloadRunning by remember(bookId) { mutableStateOf(false) }
    var autoAdvanceArmed by remember(bookId) { mutableStateOf(false) }
    val snackbarHostState = remember(bookId) { SnackbarHostState() }

    val storyId = book?.storyId
    val storyBooksFlow = remember(storyId) {
        if (storyId != null) viewModel.storyBooks(storyId) else flowOf(emptyList())
    }
    val storyChapters by storyBooksFlow.collectAsState(initial = emptyList())
    val storedChaptersFlow = remember(storyId) {
        if (storyId != null) viewModel.chapters(storyId) else flowOf(emptyList())
    }
    val storedChapters by storedChaptersFlow.collectAsState(initial = emptyList())
    var chapterRefreshNonce by remember(bookId) { mutableIntStateOf(0) }
    var chapterLoading by remember(bookId) { mutableStateOf(false) }
    var chapterError by remember(bookId) { mutableStateOf<String?>(null) }
    var chapterFetchedCount by remember(bookId) { mutableStateOf<Int?>(null) }
    var chapterFetchedNames by remember(bookId) { mutableStateOf<List<String>>(emptyList()) }
    var openingChapterUrl by remember(bookId) { mutableStateOf<String?>(null) }

    LaunchedEffect(bookId, storyId, chapterRefreshNonce, online) {
        if (storyId == null || !online) return@LaunchedEffect
        chapterLoading = true
        chapterError = null
        try {
            val fetched = viewModel.refreshChapters(bookId)
            chapterFetchedCount = fetched.size
            chapterFetchedNames = fetched.take(3).map { it.name }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            chapterError = e.message?.takeIf(String::isNotBlank)
                ?: "Couldn't refresh chapters. Check the connection and try again."
        } finally {
            chapterLoading = false
        }
    }
    LaunchedEffect(showChapters) {
        if (showChapters) chapterRefreshNonce++
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, fullscreen, keepScreenOn) {
        val window = activity?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, it.decorView) }
        val hadKeepScreenOn = window?.let { it.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0 } ?: false
        if (fullscreen) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        if (keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (hadKeepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(book?.id, pages.size) {
        val loadedBook = book
        if (!pageInitialized && loadedBook != null && pages.isNotEmpty()) {
            currentPage = loadedBook.currentPage.coerceIn(0, pages.lastIndex)
            pageInitialized = true
        }
    }

    val latestPage by rememberUpdatedState(currentPage)
    val latestInitialized by rememberUpdatedState(pageInitialized)
    DisposableEffect(bookId) {
        onDispose {
            if (latestInitialized) viewModel.updateProgress(bookId, latestPage)
        }
    }

    val initialPage = currentPage.coerceIn(0, maxOf(pages.lastIndex, 0))
    val pagerState = key(bookId, readingMode) {
        rememberPagerState(initialPage = initialPage, pageCount = { pages.size.coerceAtLeast(1) })
    }
    val listState = key(bookId, readingMode) {
        rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
    }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pageInitialized, readingMode, pages.size, pagerState, listState) {
        if (!pageInitialized || pages.isEmpty()) return@LaunchedEffect
        val startPage = currentPage.coerceIn(0, pages.lastIndex)
        if (readingMode.isContinuous) listState.scrollToItem(startPage)
        else pagerState.scrollToPage(startPage)

        val visiblePage = if (readingMode.isContinuous) {
            snapshotFlow { listState.firstVisibleItemIndex }
        } else {
            snapshotFlow { pagerState.currentPage }
        }
        visiblePage.distinctUntilChanged().collect { pageIndex ->
            val safeIndex = pageIndex.coerceIn(0, pages.lastIndex)
            currentPage = safeIndex
            viewModel.updateProgress(bookId, safeIndex)
        }
    }

    fun goToPage(targetPage: Int) {
        if (pages.isEmpty()) return
        val page = targetPage.coerceIn(0, pages.lastIndex)
        coroutineScope.launch {
            if (readingMode.isContinuous) listState.animateScrollToItem(page)
            else pagerState.animateScrollToPage(page)
        }
    }

    fun loadNextChapter() {
        if (chapterActionRunning) return
        chapterActionRunning = true
        coroutineScope.launch {
            try {
                val nextId = viewModel.importNextChapter(bookId)
                if (nextId == null) {
                    snackbarHostState.showSnackbar("No next chapter is available from this source.")
                } else {
                    navController.navigate("reader/$nextId") { launchSingleTop = true }
                }
            } catch (_: Exception) {
                snackbarHostState.showSnackbar("Couldn't load the next chapter. Check the source and connection.")
            } finally {
                chapterActionRunning = false
            }
        }
    }

    fun saveChapterOffline() {
        if (downloadRunning || book?.downloadedAt != null) return
        downloadRunning = true
        coroutineScope.launch {
            try {
                viewModel.downloadChapter(bookId)
                snackbarHostState.showSnackbar("Chapter saved for offline reading.")
            } catch (_: Exception) {
                snackbarHostState.showSnackbar("Couldn't download this chapter. Check the connection and try again.")
            } finally {
                downloadRunning = false
            }
        }
    }

    val pageCount = pages.size
    val displayedPage = if (pageCount == 0) 0 else currentPage.coerceIn(0, pageCount - 1)
    LaunchedEffect(pageInitialized, displayedPage, pageCount, autoAdvance, book?.storyId) {
        if (!pageInitialized || pageCount == 0 || book?.storyId == null) return@LaunchedEffect
        if (displayedPage < pageCount - 1) {
            autoAdvanceArmed = true
        } else if (autoAdvance && autoAdvanceArmed && !chapterActionRunning) {
            loadNextChapter()
        }
    }

    Box(Modifier.fillMaxSize().background(pageBackground.color)) {
        when {
            book == null -> ReaderLoadingState("Loading chapter…", Modifier.fillMaxSize())
            pages.isEmpty() -> ReaderErrorState(
                title = "No readable pages",
                message = "This chapter has no pages Huni can show. Go back and try another chapter.",
                modifier = Modifier.fillMaxSize(),
            )
            !pageInitialized -> ReaderLoadingState("Restoring your last page…", Modifier.fillMaxSize())
            else -> {
                Box(Modifier.fillMaxSize().background(pageBackground.color)) {
                    if (readingMode.isContinuous) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(readingMode.pageGapDp.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding = PaddingValues(vertical = readingMode.pageGapDp.dp),
                        ) {
                            itemsIndexed(pages, key = { _, page -> page.filePath }) { index, page ->
                                ReaderPageImage(
                                    page = page,
                                    referer = book?.referer,
                                    pageNumber = index + 1,
                                    mode = readingMode,
                                    scaleMode = scaleMode,
                                    online = online,
                                    modifier = Modifier.fillMaxWidth().background(pageBackground.color),
                                    onNext = { goToPage(index + 1) },
                                    onPrevious = { goToPage(index - 1) },
                                    onToggleControls = { showControls = !showControls },
                                )
                            }
                        }
                    } else if (readingMode.isVerticalPager) {
                        VerticalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            pageSpacing = 0.dp,
                        ) { index ->
                            ReaderPageImage(
                                page = pages[index],
                                referer = book?.referer,
                                pageNumber = index + 1,
                                mode = readingMode,
                                scaleMode = scaleMode,
                                online = online,
                                modifier = Modifier.fillMaxSize().background(pageBackground.color),
                                onNext = { goToPage(index + 1) },
                                onPrevious = { goToPage(index - 1) },
                                onToggleControls = { showControls = !showControls },
                            )
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            reverseLayout = readingMode.isRightToLeft,
                            pageSpacing = 0.dp,
                        ) { index ->
                            ReaderPageImage(
                                page = pages[index],
                                referer = book?.referer,
                                pageNumber = index + 1,
                                mode = readingMode,
                                scaleMode = scaleMode,
                                online = online,
                                modifier = Modifier.fillMaxSize().background(pageBackground.color),
                                onNext = { goToPage(index + 1) },
                                onPrevious = { goToPage(index - 1) },
                                onToggleControls = { showControls = !showControls },
                            )
                        }
                    }
                }
            }
        }

        val title = book?.storyTitle?.takeIf(String::isNotBlank) ?: book?.title ?: "Reader"
        val subtitle = buildString {
            book?.chapterName?.takeIf(String::isNotBlank)?.let { append(it) }
            if (pageCount > 0) {
                if (isNotEmpty()) append(" · ")
                append("Page ${displayedPage + 1} / $pageCount")
            }
        }

        AnimatedVisibility(
            visible = showControls && book != null && pages.isNotEmpty() && pageInitialized,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReaderRoundButton(
                    iconRes = R.drawable.arrow_back,
                    contentDescription = "Back",
                    onClick = { navController.popBackStack() },
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { showChapters = true },
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                ReaderRoundButton(
                    iconRes = R.drawable.more_vert,
                    contentDescription = "Reader settings",
                    onClick = { showSettings = true },
                )
            }
        }

        AnimatedVisibility(
            visible = showControls && book != null && pages.isNotEmpty() && pageInitialized,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hasPrevious = displayedPage > 0
                    ReaderRoundButton(
                        iconRes = R.drawable.skip_previous,
                        contentDescription = "Previous page",
                        onClick = { goToPage(displayedPage - 1) },
                        enabled = hasPrevious,
                        containerColor = Color.Transparent,
                        border = null,
                        shadowElevation = 0.dp,
                    )
                    if (pageCount > 1) {
                        var sliderPosition by remember(displayedPage, pageCount) {
                            mutableFloatStateOf(displayedPage.toFloat())
                        }
                        Slider(
                            value = sliderPosition,
                            onValueChange = { sliderPosition = it },
                            onValueChangeFinished = { goToPage(sliderPosition.roundToInt()) },
                            valueRange = 0f..(pageCount - 1).toFloat(),
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    val atLastPage = displayedPage >= pageCount - 1
                    val canNextChapter = atLastPage && book?.storyId != null
                    ReaderRoundButton(
                        iconRes = R.drawable.skip_next,
                        contentDescription = if (atLastPage) "Next chapter" else "Next page",
                        onClick = {
                            if (!atLastPage) goToPage(displayedPage + 1) else loadNextChapter()
                        },
                        enabled = !atLastPage || (canNextChapter && !chapterActionRunning),
                        loading = atLastPage && canNextChapter && chapterActionRunning,
                        containerColor = Color.Transparent,
                        border = null,
                        shadowElevation = 0.dp,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 84.dp, start = 12.dp, end = 12.dp),
        )
    }

    if (showChapters) {
        val rows = buildChapterRows(
            stored = storedChapters,
            localBooks = if (storyChapters.isNotEmpty()) storyChapters else listOfNotNull(book),
            currentBook = book,
        )
        val sheetCoroutineScope = rememberCoroutineScope()
        val sheetSnackbarHost = snackbarHostState
        ModalBottomSheet(
            onDismissRequest = { showChapters = false },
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
                    book?.storyTitle ?: book?.title ?: "Chapters",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        rows.isNotEmpty() -> "${rows.size} ${if (rows.size == 1) "chapter" else "chapters"}"
                        chapterLoading -> "Loading chapters…"
                        else -> "Chapters"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!online) ReaderOfflineBanner(offline = true, modifier = Modifier.fillMaxWidth())
                if (chapterLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Updating chapters…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                chapterError?.let { message ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Couldn't refresh chapters", style = MaterialTheme.typography.titleSmall)
                                Text(message, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            if (online && storyId != null) {
                                TextButton(onClick = { chapterRefreshNonce++ }) { Text("Retry") }
                            }
                        }
                    }
                }
                chapterFetchedCount?.takeIf { it == 1 }?.let {
                    Text(
                        "Source returned 1 chapter: ${chapterFetchedNames.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(rows, key = { index, row -> row.url ?: "local-$index" }) { _, chapter ->
                        val selected = chapter.isCurrent
                        val saved = chapter.book
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (selected || openingChapterUrl != null) return@clickable
                                if (saved != null) {
                                    showChapters = false
                                    sheetCoroutineScope.launch { viewModel.touchLastRead(saved.id) }
                                    navController.navigate("reader/${saved.id}") { launchSingleTop = true }
                                } else if (chapter.url != null) {
                                    openingChapterUrl = chapter.url
                                    sheetCoroutineScope.launch {
                                        try {
                                            val opened = viewModel.openChapter(bookId, chapter.url)
                                            if (opened != null) {
                                                showChapters = false
                                                navController.navigate("reader/$opened") { launchSingleTop = true }
                                            } else {
                                                sheetSnackbarHost.showSnackbar("This chapter is no longer in the source's chapter list.")
                                            }
                                        } catch (e: Exception) {
                                            sheetSnackbarHost.showSnackbar(
                                                e.message?.takeIf(String::isNotBlank)
                                                    ?: "Couldn't open this chapter. Check the connection and try again.",
                                            )
                                        } finally {
                                            openingChapterUrl = null
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        chapter.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        buildString {
                                            saved?.let { append("Page ${it.currentPage + 1}") }
                                            if (saved?.downloadedAt != null) {
                                                if (isNotEmpty()) append(" · ")
                                                append("Available offline")
                                            }
                                            if (selected) {
                                                if (isNotEmpty()) append(" · ")
                                                append("Reading now")
                                            }
                                        }.ifBlank { if (chapter.url != null) "Not opened yet" else "" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                when {
                                    openingChapterUrl != null && openingChapterUrl == chapter.url -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    selected -> Icon(
                                        painter = painterResource(R.drawable.check),
                                        contentDescription = "Current chapter",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    else -> Icon(
                                        painter = painterResource(R.drawable.arrow_forward),
                                        contentDescription = "Open chapter",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Reader settings", style = MaterialTheme.typography.headlineSmall)
                ReaderSheetSection("Reading mode")
                ReaderReadingMode.entries.forEach { mode ->
                    ReaderChoiceRow(mode.title, readingMode == mode) { readingMode = mode }
                }
                ReaderSheetSection("Image scaling")
                ReaderScaleMode.entries.forEach { scale ->
                    ReaderChoiceRow(scale.title, scaleMode == scale) { scaleMode = scale }
                }
                ReaderSheetSection("Page background")
                ReaderBackground.entries.forEach { color ->
                    ReaderChoiceRow(color.title, pageBackground == color) { pageBackground = color }
                }
                ReaderSheetSection("Options")
                ReaderSwitchRow("Automatically open the next chapter", autoAdvance, { autoAdvance = it })
                ReaderSwitchRow("Fullscreen (hide system bars)", fullscreen, { fullscreen = it })
                ReaderSwitchRow("Keep screen awake", keepScreenOn, { keepScreenOn = it })
                ReaderSheetSection("Offline")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("This chapter", style = MaterialTheme.typography.titleSmall)
                            Text(
                                when {
                                    book?.downloadedAt != null -> "Available offline"
                                    downloadRunning -> "Downloading…"
                                    else -> "Save it to read without a connection."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            enabled = book != null && pages.isNotEmpty() && book?.downloadedAt == null && !downloadRunning,
                            onClick = ::saveChapterOffline,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                when {
                                    book?.downloadedAt != null -> "Saved"
                                    downloadRunning -> "Saving…"
                                    else -> "Save offline"
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showSettings = false }, modifier = Modifier.align(Alignment.End)) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun ReaderRoundButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color? = null,
    border: BorderStroke? = null,
    shadowElevation: androidx.compose.ui.unit.Dp = 6.dp,
) {
    Surface(
        shape = CircleShape,
        color = containerColor ?: MaterialTheme.colorScheme.surface,
        border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = shadowElevation,
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(48.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(22.dp),
                    tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                )
            }
        }
    }
}

@Composable
private fun ReaderSheetSection(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
    )
}

@Composable
private fun ReaderPageImage(
    page: ReaderPageEntity,
    referer: String?,
    pageNumber: Int,
    mode: ReaderReadingMode,
    scaleMode: ReaderScaleMode,
    online: Boolean,
    modifier: Modifier,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleControls: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentOnToggle by rememberUpdatedState(onToggleControls)
    var retryCount by remember(page.filePath) { mutableIntStateOf(0) }
    val request = remember(page.filePath, referer, retryCount) {
        ImageRequest.Builder(context)
            .data(page.filePath)
            .apply {
                if (!referer.isNullOrBlank() && (page.filePath.startsWith("http://") || page.filePath.startsWith("https://"))) {
                    httpHeaders(NetworkHeaders.Builder().set("Referer", referer).build())
                }
            }
            .build()
    }
    var imageState by remember(page.filePath, retryCount) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }
    val isRemote = page.filePath.startsWith("http://") || page.filePath.startsWith("https://")
    Box(modifier.pointerInput(mode) {
        detectTapGestures { tap ->
            if (mode.isContinuous) {
                currentOnToggle()
            } else {
                val centerX = size.width * 0.35f..size.width * 0.65f
                val centerY = size.height * 0.35f..size.height * 0.65f
                if (tap.x in centerX && tap.y in centerY) {
                    currentOnToggle()
                } else {
                    val next = when (mode) {
                        ReaderReadingMode.RIGHT_TO_LEFT -> tap.x > size.width / 2f
                        ReaderReadingMode.LEFT_TO_RIGHT -> tap.x < size.width / 2f
                        ReaderReadingMode.VERTICAL -> tap.y > size.height / 2f
                        else -> false
                    }
                    if (next) currentOnNext() else currentOnPrevious()
                }
            }
        }
    }) {
        AsyncImage(
            model = request,
            contentDescription = "Page $pageNumber",
            contentScale = if (mode.isContinuous) ContentScale.FillWidth else scaleMode.contentScale(),
            onState = { imageState = it },
            modifier = Modifier.fillMaxSize(),
        )
        when (imageState) {
            is AsyncImagePainter.State.Loading, is AsyncImagePainter.State.Empty -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(32.dp),
                    strokeWidth = 3.dp,
                )
            }
            is AsyncImagePainter.State.Error -> {
                Surface(
                    modifier = Modifier.align(Alignment.Center).padding(20.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            if (!online && isRemote) "You're offline and this page isn't saved offline." else "Couldn't load this page.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Button(onClick = { retryCount += 1 }) {
                            Icon(painterResource(R.drawable.refresh), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun ReaderChoiceRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ReaderSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
