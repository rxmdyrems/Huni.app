package com.metrolist.music.reader.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavController
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.metrolist.music.R
import com.metrolist.music.constants.ReaderBackgroundKey
import com.metrolist.music.constants.ReaderAutoAdvanceKey
import com.metrolist.music.constants.ReaderFullscreenKey
import com.metrolist.music.constants.ReaderKeepScreenOnKey
import com.metrolist.music.constants.ReaderLibraryLayoutKey
import com.metrolist.music.constants.ReaderReadingModeKey
import com.metrolist.music.constants.ReaderScaleModeKey
import com.metrolist.music.reader.db.ReaderChapterWithProgress
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.ui.theme.LocalHuniGlassSurfaces
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ReaderLibraryScreen(navController: NavController, viewModel: ReaderViewModel = hiltViewModel()) {
    val books by viewModel.books.collectAsState()
    val savedStories by viewModel.stories.collectAsState()
    val catalogBooks by viewModel.allStoryChapters.collectAsState()
    var detailStory by remember { mutableStateOf<ReaderStory?>(null) }
    var libraryLayout by rememberEnumPreference(ReaderLibraryLayoutKey, ReaderLibraryLayout.BLOCKS)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { viewModel.importUris(it) }
    val localStories = remember(books, savedStories, catalogBooks) {
        val entities = savedStories.associateBy { it.id }
        val grouped = books.groupBy { it.storyId ?: it.id }
        (entities.keys + grouped.keys).distinct().mapNotNull { id ->
            val chapters = grouped[id].orEmpty().sortedByDescending { if (it.lastReadAt > 0L) it.lastReadAt else it.addedAt }
            val entity = entities[id]
            if (entity == null && chapters.isEmpty()) null else ReaderStory(
                id = id, title = entity?.title ?: chapters.firstOrNull()?.storyTitle ?: chapters.firstOrNull()?.title?.substringBefore(" — ").orEmpty(),
                resumeBook = chapters.firstOrNull(), chapters = chapters,
                coverUrl = entity?.coverUrl ?: chapters.firstNotNullOfOrNull { it.coverUrl },
                lastReadAt = chapters.firstOrNull()?.lastReadAt ?: entity?.updatedAt ?: 0L,
                sourceName = entity?.sourceName ?: chapters.firstOrNull()?.sourceName.orEmpty(),
                author = entity?.author?.takeIf(String::isNotBlank),
                catalogCount = catalogBooks.count { it.storyId == id },
                hasSource = entity != null,
            )
        }.sortedByDescending { it.lastReadAt }
    }
    val continueStories = localStories.filter { it.resumeBook?.let { book -> book.lastReadAt > 0L && book.currentPage > 0 } == true }
    val recentlyAccessedStories = localStories.filter { it.resumeBook?.let { book -> book.lastReadAt > book.addedAt && book.currentPage == 0 } == true }
    val glass = LocalHuniGlassSurfaces.current
    val librarySnackbar = remember { SnackbarHostState() }
    Scaffold(snackbarHost = { SnackbarHost(librarySnackbar) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(12.dp))
                Text("Your stories", style = MaterialTheme.typography.headlineMedium)
                Text("Pick up where you left off, or add a story to your library.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(modifier = Modifier.weight(1f), onClick = { launcher.launch(arrayOf("application/zip", "application/x-cbz", "image/*")) }) {
                        Icon(painterResource(R.drawable.library_music_outlined), contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Import files", maxLines = 1)
                    }
                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { navController.navigate("reader/extensions") }) { Text("Browse sources", maxLines = 1) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Library", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    FilterChip(libraryLayout == ReaderLibraryLayout.BLOCKS, { libraryLayout = ReaderLibraryLayout.BLOCKS }, label = { Text("Blocks") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(libraryLayout == ReaderLibraryLayout.BIG_TYPE, { libraryLayout = ReaderLibraryLayout.BIG_TYPE }, label = { Text("Big type") })
                }
            }
            if (localStories.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Your reader library is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else if (libraryLayout == ReaderLibraryLayout.BLOCKS) {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(18.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (continueStories.isNotEmpty()) item(key = "continue-rail") {
                        StoryRail(stringResource(R.string.reader_continue_reading), continueStories, true, glass,
                            onOpen = { story -> detailStory = story },
                            onResume = { story -> story.resumeBook?.let { navController.navigate("reader/${it.id}") } },
                            onDelete = { story -> viewModel.deleteStory(story.id, story.chapters) })
                    }
                    if (recentlyAccessedStories.isNotEmpty()) item(key = "recent-rail") {
                        StoryRail(stringResource(R.string.reader_recently_accessed), recentlyAccessedStories, true, glass,
                            onOpen = { story -> detailStory = story },
                            onResume = { story -> story.resumeBook?.let { navController.navigate("reader/${it.id}") } },
                            onDelete = { story -> viewModel.deleteStory(story.id, story.chapters) })
                    }
                    item(key = "library-rail") {
                        StoryRail("Your library", localStories, false, glass,
                            onOpen = { story -> detailStory = story },
                            onResume = { story -> story.resumeBook?.let { navController.navigate("reader/${it.id}") } },
                            onDelete = { story -> viewModel.deleteStory(story.id, story.chapters) })
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(localStories, key = { it.id }) { story -> ReaderStoryCard(story, true,
                        onResume = { story.resumeBook?.let { navController.navigate("reader/${it.id}") } ?: run { detailStory = story } },
                        onOpenChapters = { detailStory = story },
                        onDelete = { viewModel.deleteStory(story.id, story.chapters) }) }
                }
            }
        }
    }
    detailStory?.let { story ->
        val catalog by viewModel.chapterCatalog(story.id).collectAsState(initial = emptyList())
        val catalogUrls = remember(catalog) { catalog.mapTo(mutableSetOf()) { it.chapterUrl } }
        val detailChapters = remember(story, catalog, catalogUrls) {
            val localOnly = story.chapters.filter { it.chapterUrl == null || it.chapterUrl !in catalogUrls }
                .mapIndexed { index, chapter ->
                    ReaderChapterWithProgress(
                        storyId = story.id,
                        chapterUrl = chapter.chapterUrl ?: chapter.id,
                        chapterName = chapter.chapterName ?: chapter.title,
                        chapterNumber = -1f,
                        dateUpload = chapter.addedAt,
                        scanlator = null,
                        sortOrder = catalog.size + index,
                        localBookId = chapter.id,
                        currentPage = chapter.currentPage,
                        pageCount = null,
                        downloadedAt = chapter.downloadedAt,
                        lastReadAt = chapter.lastReadAt,
                    )
                }
            catalog + localOnly
        }
        var refreshing by remember(story.id) { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        AlertDialog(onDismissRequest = { detailStory = null }, title = { Text(story.title) },
            text = { Column(Modifier.heightIn(max = 500.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${maxOf(catalog.size, detailChapters.size)} chapters · ${story.sourceName}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    if (story.hasSource) TextButton(enabled = !refreshing, onClick = { refreshing = true; scope.launch { try { viewModel.refreshStoryCatalog(story.id); librarySnackbar.showSnackbar("Chapter catalog refreshed.") } catch (error: Exception) { librarySnackbar.showSnackbar(error.message ?: "Couldn't refresh this story. Check the source and connection.") } finally { refreshing = false } } }) { Text(if (refreshing) "Refreshing…" else "Refresh") }
                }
                story.author?.let { Text("Author: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (detailChapters.isEmpty()) Text("No chapters have been imported yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(detailChapters, key = { "${it.storyId}:${it.chapterUrl}" }) { chapter ->
                        TextButton(onClick = {
                            scope.launch { try {
                                val id = chapter.localBookId ?: viewModel.openCatalogChapter(story.id, chapter.chapterUrl)
                                detailStory = null; navController.navigate("reader/$id")
                            } catch (error: Exception) { librarySnackbar.showSnackbar(error.message ?: "Couldn't open this chapter. Check the source and connection.") }
                        } }, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                val completed = chapter.pageCount != null && chapter.pageCount > 0 && (chapter.currentPage ?: 0) >= chapter.pageCount - 1
                                if (completed) Icon(painterResource(R.drawable.check), contentDescription = "Read", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                                    Text(chapter.chapterName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(when {
                                        completed -> "Completed"
                                        chapter.localBookId != null -> "Continued · page ${(chapter.currentPage ?: 0) + 1}${chapter.downloadedAt?.let { " · Offline" } ?: ""}"
                                        else -> "Unread"
                                    }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } }, confirmButton = { TextButton(onClick = { detailStory = null }) { Text("Close") } }, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .94f else 1f), shape = MaterialTheme.shapes.large)
    }
}

@Composable
private fun StoryRail(title: String, stories: List<ReaderStory>, continuing: Boolean, glass: Boolean,
    onOpen: (ReaderStory) -> Unit, onResume: (ReaderStory) -> Unit, onDelete: (ReaderStory) -> Unit) {
    Column {
        Text(title, Modifier.padding(start = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(stories, key = { it.id }) { story ->
                Column(Modifier.width(156.dp).clickable { onOpen(story) }) {
                    Box(Modifier.fillMaxWidth().height(214.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))) {
                        ReaderStoryCover(story.coverUrl, story.sourceName, Modifier.fillMaxSize(), story.title)
                        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().clickable { onOpen(story) }, color = MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .92f else 1f), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(10.dp)) {
                                Text(story.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${maxOf(story.catalogCount, story.chapters.size)} chapters · ${story.resumeBook?.let { "Page ${it.currentPage + 1}" } ?: "Saved story"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    if (continuing) TextButton(onClick = { onResume(story) }, modifier = Modifier.fillMaxWidth()) { Text("Resume") }
                    else Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onOpen(story) }, modifier = Modifier.weight(1f)) { Text("Details") }
                        IconButton(onClick = { onDelete(story) }) { Icon(painterResource(R.drawable.delete), contentDescription = "Remove story") }
                    }
                }
            }
        }
    }
}

@Composable
fun ReaderScreen(bookId: String, navController: NavController, viewModel: ReaderViewModel = hiltViewModel()) {
    val book by viewModel.book(bookId).collectAsState(initial = null)
    val pages by viewModel.pages(bookId).collectAsState(initial = emptyList())
    var readingMode by rememberEnumPreference(ReaderReadingModeKey, ReaderReadingMode.RIGHT_TO_LEFT)
    var scaleMode by rememberEnumPreference(ReaderScaleModeKey, ReaderScaleMode.FIT_SCREEN)
    var pageBackground by rememberEnumPreference(ReaderBackgroundKey, ReaderBackground.BLACK)
    var fullscreen by rememberPreference(ReaderFullscreenKey, false)
    var keepScreenOn by rememberPreference(ReaderKeepScreenOnKey, false)
    var autoAdvance by rememberPreference(ReaderAutoAdvanceKey, false)
    var showControls by remember(bookId) { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var showChapterMenu by remember { mutableStateOf(false) }
    var showOptions by remember { mutableStateOf(false) }
    var showStoryInfo by remember { mutableStateOf(false) }
    val storyCatalog by viewModel.chapterCatalog(book?.storyId.orEmpty()).collectAsState(initial = emptyList())
    val glass = LocalHuniGlassSurfaces.current
    val previousChapterDirection = stringResource(R.string.reader_previous_direction)
    val nextChapterDirection = stringResource(R.string.reader_next_direction)
    val noPreviousChapterMessage = stringResource(R.string.reader_no_adjacent_chapter, previousChapterDirection)
    val noNextChapterMessage = stringResource(R.string.reader_no_adjacent_chapter, nextChapterDirection)
    val previousChapterErrorMessage = stringResource(R.string.reader_adjacent_chapter_error, previousChapterDirection)
    val nextChapterErrorMessage = stringResource(R.string.reader_adjacent_chapter_error, nextChapterDirection)
    var currentPage by remember(bookId) { mutableIntStateOf(0) }
    var pageInitialized by remember(bookId) { mutableStateOf(false) }
    var chapterActionRunning by remember(bookId) { mutableStateOf(false) }
    var downloadRunning by remember(bookId) { mutableStateOf(false) }
    var autoAdvanceArmed by remember(bookId) { mutableStateOf(false) }
    val snackbarHostState = remember(bookId) { SnackbarHostState() }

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

    fun loadAdjacentChapter(previous: Boolean) {
        if (chapterActionRunning) return
        chapterActionRunning = true
        coroutineScope.launch {
            try {
                val chapterId = if (previous) viewModel.importPreviousChapter(bookId) else viewModel.importNextChapter(bookId)
                if (chapterId == null) {
                    snackbarHostState.showSnackbar(if (previous) noPreviousChapterMessage else noNextChapterMessage)
                } else {
                    navController.navigate("reader/$chapterId") { launchSingleTop = true }
                }
            } catch (_: Exception) {
                snackbarHostState.showSnackbar(if (previous) previousChapterErrorMessage else nextChapterErrorMessage)
            } finally {
                chapterActionRunning = false
            }
        }
    }

    fun loadNextChapter() = loadAdjacentChapter(previous = false)
    fun loadPreviousChapter() = loadAdjacentChapter(previous = true)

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
    Scaffold(
        containerColor = pageBackground.color,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showControls) {
                TopAppBar(
                    title = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glass) .65f else .35f), androidx.compose.foundation.shape.RoundedCornerShape(24.dp)),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .88f else 1f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                        ) {
                            Box {
                                TextButton(onClick = { showChapterMenu = true }, modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp)) {
                                    Text(book?.chapterName ?: book?.title ?: "Choose chapter", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                DropdownMenu(expanded = showChapterMenu, onDismissRequest = { showChapterMenu = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                                    storyCatalog.forEach { chapter ->
                                        val chapterCompleted = chapter.pageCount != null && chapter.pageCount > 0 && (chapter.currentPage ?: 0) >= chapter.pageCount - 1
                                        DropdownMenuItem(text = { Column {
                                            Text((if (chapterCompleted) "✓  " else "") + chapter.chapterName, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (chapter.localBookId == book?.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                            Text(when {
                                                chapterCompleted -> "Completed"
                                                chapter.localBookId == book?.id -> "Current chapter"
                                                chapter.localBookId != null -> "Continued · page ${(chapter.currentPage ?: 0) + 1}"
                                                else -> "Unread"
                                            }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } }, onClick = {
                                            showChapterMenu = false
                                            coroutineScope.launch { try {
                                                val target = chapter.localBookId ?: viewModel.openCatalogChapter(chapter.storyId, chapter.chapterUrl)
                                                navController.navigate("reader/$target") { launchSingleTop = true }
                                            } catch (_: Exception) { snackbarHostState.showSnackbar("Couldn't open this chapter. Check the source and connection.") } }
                                        })
                                    }
                                }
                            }
                        }
                    } },
                    navigationIcon = { IconButton(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier.size(48.dp)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .82f else 1f), androidx.compose.foundation.shape.CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glass) .65f else .35f), androidx.compose.foundation.shape.CircleShape),
                    ) {
                        Icon(painterResource(R.drawable.arrow_back), contentDescription = "Back")
                    } },
                    actions = { Box {
                        IconButton(
                            onClick = { showOptions = true },
                            modifier = Modifier.size(48.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .82f else 1f), androidx.compose.foundation.shape.CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glass) .65f else .35f), androidx.compose.foundation.shape.CircleShape),
                        ) { Icon(painterResource(R.drawable.more_vert), contentDescription = "Reader options") }
                        DropdownMenu(expanded = showOptions, onDismissRequest = { showOptions = false }) {
                            DropdownMenuItem(text = { Text("Story info") }, onClick = { showOptions = false; showStoryInfo = true })
                            DropdownMenuItem(text = { Text("Reader settings") }, onClick = { showOptions = false; showSettings = true })
                            DropdownMenuItem(text = { Text(if (book?.downloadedAt != null) "Available offline" else if (downloadRunning) "Downloading…" else "Download chapter") }, enabled = book?.downloadedAt == null && !downloadRunning, onClick = { showOptions = false; saveChapterOffline() })
                            DropdownMenuItem(text = { Text(stringResource(if (chapterActionRunning) R.string.reader_loading_chapter else R.string.reader_previous_chapter)) }, enabled = !chapterActionRunning && book?.storyId != null, onClick = { showOptions = false; loadPreviousChapter() })
                            DropdownMenuItem(text = { Text(stringResource(if (chapterActionRunning) R.string.reader_loading_chapter else R.string.reader_next_chapter)) }, enabled = !chapterActionRunning && book?.storyId != null, onClick = { showOptions = false; loadNextChapter() })
                        }
                    } },
                )
            }
        },
    ) { padding ->
        when {
            book == null -> ReaderMessage("Loading reader…", Modifier.fillMaxSize().padding(padding))
            pages.isEmpty() -> ReaderMessage("No readable pages found.", Modifier.fillMaxSize().padding(padding))
            !pageInitialized -> ReaderMessage("Restoring reading position…", Modifier.fillMaxSize().padding(padding))
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(pageBackground.color),
                ) {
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
                                modifier = Modifier.fillMaxSize().background(pageBackground.color),
                                onNext = { goToPage(index + 1) },
                                onPrevious = { goToPage(index - 1) },
                                onToggleControls = { showControls = !showControls },
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(animationSpec = tween(160)) + slideInVertically(animationSpec = tween(160)) { it / 5 },
                    exit = fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { it / 5 },
                ) {
                    ReaderNavigationControls(
                        currentPage = displayedPage,
                        pageCount = pageCount,
                        onPrevious = { goToPage(displayedPage - 1) },
                        onNext = { goToPage(displayedPage + 1) },
                        onSeek = ::goToPage,
                        canLoadPreviousChapter = book?.storyId != null,
                        onPreviousChapter = ::loadPreviousChapter,
                        canLoadNextChapter = book?.storyId != null,
                        chapterLoading = chapterActionRunning,
                        onNextChapter = ::loadNextChapter,
                        glass = glass,
                    )
                }
            }
        }
    }

    if (showStoryInfo) AlertDialog(onDismissRequest = { showStoryInfo = false }, title = { Text(book?.storyTitle ?: "Story info") }, text = { Text(listOfNotNull(book?.sourceName, book?.chapterName, book?.storyId).joinToString("\n")) }, confirmButton = { TextButton(onClick = { showStoryInfo = false }) { Text("Close") } }, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .94f else 1f), shape = MaterialTheme.shapes.large)

    if (showSettings) {
        ReaderSettingsDialog(
            readingMode = readingMode,
            onReadingModeChange = { readingMode = it },
            scaleMode = scaleMode,
            onScaleModeChange = { scaleMode = it },
            background = pageBackground,
            onBackgroundChange = { pageBackground = it },
            fullscreen = fullscreen,
            onFullscreenChange = { fullscreen = it },
            keepScreenOn = keepScreenOn,
            onKeepScreenOnChange = { keepScreenOn = it },
            autoAdvance = autoAdvance,
            onAutoAdvanceChange = { autoAdvance = it },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun ReaderPageImage(
    page: com.metrolist.music.reader.db.ReaderPageEntity,
    referer: String?,
    pageNumber: Int,
    mode: ReaderReadingMode,
    scaleMode: ReaderScaleMode,
    modifier: Modifier,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleControls: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentOnToggle by rememberUpdatedState(onToggleControls)
    val request = remember(page.filePath, referer) {
        ImageRequest.Builder(context)
            .data(page.filePath)
            .apply {
                if (!referer.isNullOrBlank() && (page.filePath.startsWith("http://") || page.filePath.startsWith("https://"))) {
                    httpHeaders(NetworkHeaders.Builder().set("Referer", referer).build())
                }
            }
            .build()
    }
    val pageImagePainter = rememberAsyncImagePainter(model = request)
    val pageImageState by pageImagePainter.state.collectAsState()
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
        Image(
            painter = pageImagePainter,
            contentDescription = "Page $pageNumber",
            contentScale = if (mode.isContinuous) androidx.compose.ui.layout.ContentScale.FillWidth else scaleMode.contentScale(),
            modifier = Modifier.fillMaxSize(),
        )
        if (pageImageState is AsyncImagePainter.State.Error) {
            Text(
                "Couldn't load this page. Check the connection or source image URL.",
                Modifier.align(Alignment.Center).padding(20.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ReaderNavigationControls(
    currentPage: Int,
    pageCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Int) -> Unit,
    canLoadPreviousChapter: Boolean,
    onPreviousChapter: () -> Unit,
    canLoadNextChapter: Boolean,
    chapterLoading: Boolean,
    onNextChapter: () -> Unit,
    glass: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (glass) .88f else 1f),
        border = if (glass) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .7f)) else null,
        tonalElevation = if (glass) 0.dp else 1.dp,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(enabled = currentPage > 0, onClick = onPrevious) { Text(stringResource(R.string.previous)) }
                Text("${currentPage + 1} / $pageCount", style = MaterialTheme.typography.labelLarge)
                TextButton(enabled = currentPage < pageCount - 1, onClick = onNext) { Text(stringResource(R.string.next)) }
            }
            if (pageCount > 1) {
                var sliderPosition by remember(currentPage, pageCount) { mutableFloatStateOf(currentPage.toFloat()) }
                Slider(
                    value = sliderPosition,
                    onValueChange = { sliderPosition = it },
                    onValueChangeFinished = { onSeek(sliderPosition.roundToInt()) },
                    valueRange = 0f..(pageCount - 1).toFloat(),
                )
            }
            if ((currentPage == 0 && canLoadPreviousChapter) || (currentPage == pageCount - 1 && canLoadNextChapter)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (currentPage == 0 && canLoadPreviousChapter) {
                        TextButton(enabled = !chapterLoading, onClick = onPreviousChapter) {
                            Text(stringResource(if (chapterLoading) R.string.reader_loading_chapter else R.string.reader_previous_chapter))
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    if (currentPage == pageCount - 1 && canLoadNextChapter) {
                        TextButton(enabled = !chapterLoading, onClick = onNextChapter) {
                            Text(stringResource(if (chapterLoading) R.string.reader_loading_chapter else R.string.reader_next_chapter))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderSettingsDialog(
    readingMode: ReaderReadingMode,
    onReadingModeChange: (ReaderReadingMode) -> Unit,
    scaleMode: ReaderScaleMode,
    onScaleModeChange: (ReaderScaleMode) -> Unit,
    background: ReaderBackground,
    onBackgroundChange: (ReaderBackground) -> Unit,
    fullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    autoAdvance: Boolean,
    onAutoAdvanceChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reader settings") },
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (LocalHuniGlassSurfaces.current) .94f else 1f),
        shape = MaterialTheme.shapes.large,
        text = {
            Column(
                Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("Reading mode", style = MaterialTheme.typography.titleSmall)
                ReaderReadingMode.entries.forEach { mode ->
                    ReaderChoiceRow(mode.title, readingMode == mode) { onReadingModeChange(mode) }
                }
                Spacer(Modifier.height(8.dp))
                Text("Image scaling", style = MaterialTheme.typography.titleSmall)
                ReaderScaleMode.entries.forEach { scale ->
                    ReaderChoiceRow(scale.title, scaleMode == scale) { onScaleModeChange(scale) }
                }
                Spacer(Modifier.height(8.dp))
                Text("Page background", style = MaterialTheme.typography.titleSmall)
                ReaderBackground.entries.forEach { color ->
                    ReaderChoiceRow(color.title, background == color) { onBackgroundChange(color) }
                }
                Spacer(Modifier.height(8.dp))
                ReaderSwitchRow("Automatically open the next chapter", autoAdvance, onAutoAdvanceChange)
                Spacer(Modifier.height(8.dp))
                ReaderSwitchRow("Fullscreen (hide system bars)", fullscreen, onFullscreenChange)
                ReaderSwitchRow("Keep screen awake", keepScreenOn, onKeepScreenOnChange)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun ReaderChoiceRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(title, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReaderSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ReaderMessage(message: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(message)
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }


private data class ReaderStory(
    val id: String,
    val title: String,
    val resumeBook: com.metrolist.music.reader.db.ReaderBookEntity?,
    val chapters: List<com.metrolist.music.reader.db.ReaderBookEntity>,
    val coverUrl: String?,
    val lastReadAt: Long,
    val sourceName: String,
    val author: String?,
    val catalogCount: Int,
    val hasSource: Boolean,
)

@Composable
private fun ReaderStoryCard(
    story: ReaderStory,
    bigType: Boolean,
    onResume: () -> Unit,
    onOpenChapters: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val coverRequest = remember(story.coverUrl, story.resumeBook?.referer) {
        ImageRequest.Builder(context).data(story.coverUrl).apply {
            val referer = story.resumeBook?.referer
            if (!referer.isNullOrBlank() && story.coverUrl?.startsWith("http") == true) {
                httpHeaders(NetworkHeaders.Builder().set("Referer", referer).build())
            }
        }.build()
    }
    Card(
        Modifier.fillMaxWidth()
            .then(if (!bigType) Modifier.fillMaxHeight() else Modifier)
            .clickable(onClick = onOpenChapters),
    ) {
        if (bigType) {
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ReaderStoryCover(story.coverUrl, story.sourceName, Modifier.size(width = 92.dp, height = 128.dp), story.title)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(story.title, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    story.author?.let { Text("Author: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Text(
                        story.resumeBook?.chapterName ?: story.sourceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${story.chapters.size} chapter${if (story.chapters.size == 1) "" else "s"} · resume at page ${(story.resumeBook?.currentPage ?: 0) + 1}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (story.resumeBook?.downloadedAt != null) {
                        Text("Available offline", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onResume, modifier = Modifier.weight(1f)) { Text("Resume") }
                        IconButton(onClick = onDelete) {
                            Icon(painterResource(R.drawable.delete), contentDescription = "Remove story")
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                ReaderStoryCover(story.coverUrl, story.sourceName, Modifier.fillMaxWidth().height(132.dp), story.title)
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(story.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    story.author?.let { Text("Author: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Text(
                        story.resumeBook?.chapterName ?: story.sourceName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Page ${(story.resumeBook?.currentPage ?: 0) + 1} · ${story.chapters.size} chapter${if (story.chapters.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (story.resumeBook?.downloadedAt != null) {
                        Text("Available offline", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onResume, modifier = Modifier.weight(1f)) { Text("Resume") }
                        IconButton(onClick = onDelete) {
                            Icon(painterResource(R.drawable.delete), contentDescription = "Remove story")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderStoryCover(url: String?, referer: String?, modifier: Modifier, title: String) {
    val context = LocalContext.current
    val request = remember(url, referer) { ImageRequest.Builder(context).data(url).apply {
        if (!referer.isNullOrBlank() && url?.startsWith("http") == true) httpHeaders(NetworkHeaders.Builder().set("Referer", referer).build())
    }.build() }
    if (url == null) Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        Icon(painterResource(R.drawable.library_music_outlined), contentDescription = "$title cover", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
    } else AsyncImage(model = request, contentDescription = "$title cover", contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = modifier)
}
