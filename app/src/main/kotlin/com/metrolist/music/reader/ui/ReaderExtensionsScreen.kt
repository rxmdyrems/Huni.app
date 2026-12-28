package com.metrolist.music.reader.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.metrolist.music.R
import com.metrolist.music.data.model.ExtensionMeta
import com.metrolist.music.data.model.ExtensionSourceMeta
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.launch

@Composable
fun ReaderExtensionsScreen(
    navController: NavController,
    extensionId: String? = null,
    viewModel: ReaderExtensionsViewModel = hiltViewModel(),
    readerViewModel: ReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var repoDialog by remember { mutableStateOf(false) }
    var editingRepoUrl by remember { mutableStateOf<String?>(null) }
    var repoUrlDraft by rememberSaveable { mutableStateOf("") }
    var repoLabelDraft by rememberSaveable { mutableStateOf("") }
    var uninstallTarget by remember { mutableStateOf<ExtensionMeta?>(null) }
    var openingChapter by remember { mutableStateOf(false) }

    LaunchedEffect(extensionId, state.installed) {
        if (extensionId != null && state.selectedPackage != extensionId && state.installed.any { it.pkg == extensionId }) {
            viewModel.selectInstalled(extensionId)
        }
    }

    val backAction: () -> Unit = when {
        state.matchSource != null -> viewModel::dismissMatch
        state.selectedManga != null -> viewModel::backToResults
        state.selectedSourceId != null && (state.showAll || state.listKind == ReaderSourceListKind.SEARCH) -> viewModel::backToSourceHome
        state.selectedSourceId != null -> viewModel::backToSources
        state.selectedPackage != null -> {
            if (extensionId != null) {
                { navController.navigateUp() }
            } else {
                viewModel::backToExtensions
            }
        }
        else -> { { navController.navigateUp() } }
    }
    BackHandler(enabled = true) { backAction() }

    fun openChapter(chapter: SChapter) {
        if (openingChapter) return
        val manga = state.details ?: state.selectedManga ?: return
        val sourcePackage = state.selectedPackage ?: return
        val sourceId = state.selectedSourceId ?: return
        val sourceName = state.selectedSourceName ?: "Mihon source"
        val referer = state.sourceReferer
        val storyId = readerStoryId(sourcePackage, sourceId, manga.url)
        openingChapter = true
        scope.launch {
            try {
                // Keep a chapter that is already in the library, with its saved page.
                val existing = readerViewModel.existingChapter(storyId, chapter.url)
                if (existing != null) {
                    readerViewModel.touchLastRead(existing.id)
                    navController.navigate("reader/${existing.id}")
                    return@launch
                }
                val pageUrls = viewModel.pages(chapter)
                val bookId = readerViewModel.importRemoteChapter(
                    title = "${manga.title} — ${chapter.name}",
                    sourceName = sourceName,
                    pageUrls = pageUrls,
                    referer = referer,
                    storyId = storyId,
                    storyTitle = manga.title,
                    chapterUrl = chapter.url,
                    chapterName = chapter.name,
                    mangaUrl = manga.url,
                    sourcePackage = sourcePackage,
                    sourceId = sourceId,
                    coverUrl = manga.thumbnail_url?.takeIf(String::isNotBlank),
                )
                navController.navigate("reader/$bookId")
            } catch (error: Exception) {
                val message = error.message?.takeIf(String::isNotBlank) ?: "Source may be broken. Try updating."
                viewModel.showError(message)
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            } finally {
                openingChapter = false
            }
        }
    }

    if (state.selectedManga != null) {
        ReaderDetailsScreen(
            state = state,
            viewModel = viewModel,
            readerViewModel = readerViewModel,
            onBack = viewModel::backToResults,
            onOpenBook = { bookId -> navController.navigate("reader/$bookId") },
            onOpenChapter = { chapter -> openChapter(chapter) },
            openingChapter = openingChapter,
        )
    } else if (state.selectedSourceId != null) {
        ReaderSourcePage(
            state = state,
            viewModel = viewModel,
            onBack = viewModel::backToSources,
            onOpenManga = viewModel::openManga,
        )
    } else {
        val topTitle = when {
            state.selectedPackage != null -> state.selectedExtensionName
                ?: state.installed.firstOrNull { it.pkg == state.selectedPackage }?.name
                ?: "Extension sources"
            else -> "Sources"
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(topTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        IconButton(onClick = backAction) {
                            Icon(painterResource(R.drawable.arrow_back), contentDescription = "Back")
                        }
                    },
                )
            },
        ) { padding ->
            when {
                state.selectedPackage != null -> SourceChooser(
                    state.selectedPackage!!,
                    state.sources,
                    Modifier.fillMaxSize().padding(padding),
                    onSource = viewModel::selectSource,
                )
                else -> Column(Modifier.fillMaxSize().padding(padding)) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Installed") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Browse") })
                    }
                    ReaderOfflineBanner(offline = state.offline)
                    if (selectedTab == 0) {
                        InstalledExtensions(
                            state = state,
                            onOpen = { meta -> navController.navigate("reader/extensions/${meta.pkg}") },
                            onUninstall = { uninstallTarget = it },
                        )
                    } else {
                        BrowseExtensions(
                            state = state,
                            viewModel = viewModel,
                            onEditRepo = { entry ->
                                editingRepoUrl = entry?.url
                                repoUrlDraft = entry?.url.orEmpty()
                                repoLabelDraft = entry?.label.orEmpty()
                                repoDialog = true
                            },
                        )
                    }
                }
            }
        }
    }

    if (repoDialog) {
        AlertDialog(
            onDismissRequest = { repoDialog = false },
            title = { Text(if (editingRepoUrl == null) "Add repository" else "Edit repository") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(repoLabelDraft, { repoLabelDraft = it }, label = { Text("Label") }, singleLine = true)
                    OutlinedTextField(repoUrlDraft, { repoUrlDraft = it }, label = { Text("Repository index URL") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editingRepoUrl == null) viewModel.addRepo(repoUrlDraft.trim(), repoLabelDraft.trim())
                    else viewModel.updateRepo(editingRepoUrl!!, repoUrlDraft.trim(), repoLabelDraft.trim())
                    repoDialog = false
                }, enabled = repoUrlDraft.isNotBlank() && (editingRepoUrl != null || repoLabelDraft.isNotBlank())) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { repoDialog = false }) { Text("Cancel") } },
        )
    }

    uninstallTarget?.let { meta ->
        AlertDialog(
            onDismissRequest = { uninstallTarget = null },
            title = { Text("Uninstall ${meta.name}?") },
            text = { Text("The extension APK and its installed entry will be removed from this device.") },
            confirmButton = { TextButton(onClick = { viewModel.remove(meta.pkg); uninstallTarget = null }) { Text("Uninstall") } },
            dismissButton = { TextButton(onClick = { uninstallTarget = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InstalledExtensions(
    state: ReaderExtensionState,
    onOpen: (ExtensionMeta) -> Unit,
    onUninstall: (ExtensionMeta) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ExtensionError(state.error)
        if (state.installed.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("No extensions installed yet.", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Open Browse to add a repository and install a source.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
                items(state.installed, key = { it.pkg }) { meta ->
                    Card(Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(meta) }, onLongClick = { onUninstall(meta) })) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ExtensionArtwork(meta)
                            Column(Modifier.weight(1f)) {
                                Text(meta.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${meta.lang} · v${meta.version} · hold to uninstall", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { onOpen(meta) }) { Text("Browse") }
                        }
                    }
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun BrowseExtensions(
    state: ReaderExtensionState,
    viewModel: ReaderExtensionsViewModel,
    onEditRepo: (com.metrolist.music.data.model.RepoEntry?) -> Unit,
) {
    var selectedLanguage by rememberSaveable { mutableStateOf("all") }
    val languages = remember(state.catalog) {
        state.catalog.flatMap { meta ->
            (meta.sources.map { it.lang } + meta.lang).filter { it.isNotBlank() && !it.equals("all", true) }
        }.distinctBy { it.lowercase() }.sortedBy(::readerLanguageName)
    }
    val filtered = remember(state.catalog, state.catalogQuery, selectedLanguage) {
        val query = state.catalogQuery.trim().lowercase()
        state.catalog.filter { meta ->
            val matchesQuery = query.isBlank() || meta.name.lowercase().contains(query) ||
                meta.pkg.lowercase().contains(query) || meta.lang.lowercase().contains(query) ||
                meta.sources.any { it.lang.lowercase().contains(query) }
            val matchesLanguage = selectedLanguage == "all" ||
                meta.sources.any { it.lang.equals(selectedLanguage, ignoreCase = true) } ||
                (meta.sources.isEmpty() && meta.lang.equals(selectedLanguage, ignoreCase = true))
            matchesQuery && matchesLanguage
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Repositories", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onEditRepo(null) }) { Text("Add") }
            }
            if (state.repos.isEmpty()) {
                Text("Add a repository index URL to browse extensions.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                state.repos.forEach { repo ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(repo.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(repo.url, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onEditRepo(repo) }) { Text("Edit") }
                            TextButton(onClick = { viewModel.removeRepo(repo.url) }) { Text("Remove") }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = state.catalogQuery,
                onValueChange = viewModel::setCatalogQuery,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search extensions") },
                singleLine = true,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Catalog", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = viewModel::refreshCatalog, enabled = !state.loading) { Text("Refresh") }
            }
            LanguageFilterPicker(languages, selectedLanguage) { selectedLanguage = it }
            ExtensionError(state.error)
            if (state.loading && state.installingPkg == null) LinearLoading()
            if (!state.loading && state.catalog.isEmpty() && state.error == null) {
                Text(
                    if (state.repos.isEmpty()) "No repositories yet. Add one above." else "No extensions found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(filtered, key = { it.pkg }) { meta ->
            val installedMeta = state.installed.firstOrNull { it.pkg == meta.pkg }
            val installed = installedMeta != null
            val hasUpdate = installedMeta != null && meta.code > installedMeta.code
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExtensionArtwork(meta)
                    Column(Modifier.weight(1f)) {
                        Text(meta.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${meta.lang} · v${meta.version}${if (meta.nsfw) " · NSFW" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    when {
                        hasUpdate -> TextButton(onClick = { viewModel.install(meta) }) { Text("Update") }
                        installed -> Text("Installed", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp))
                        state.installingPkg == meta.pkg -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        else -> TextButton(onClick = { if (state.failedInstallPkg == meta.pkg) viewModel.retryInstall(meta.pkg) else viewModel.install(meta) }) { Text(if (state.failedInstallPkg == meta.pkg) "Retry" else "Install") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun ExtensionArtwork(meta: ExtensionMeta) {
    val modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
    if (meta.iconUrl.isBlank()) {
        Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Text(meta.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    } else {
        val context = LocalContext.current
        val request = remember(meta.iconUrl) { ImageRequest.Builder(context).data(meta.iconUrl).build() }
        AsyncImage(model = request, contentDescription = "${meta.name} icon", modifier = modifier, contentScale = ContentScale.Crop)
    }
}

@Composable
private fun SourceChooser(
    pkg: String,
    sources: List<ExtensionSourceMeta>,
    modifier: Modifier,
    onSource: (String, ExtensionSourceMeta) -> Unit,
) {
    var selectedLanguage by rememberSaveable(pkg) { mutableStateOf("all") }
    val languages = remember(sources) {
        sources.map { it.lang }.filter(String::isNotBlank).distinctBy { it.lowercase() }.sortedBy(::readerLanguageName)
    }
    val visibleSources = if (selectedLanguage == "all") sources else sources.filter {
        it.lang.equals(selectedLanguage, ignoreCase = true)
    }
    Column(modifier.padding(16.dp)) {
        Text("Choose a source", style = MaterialTheme.typography.titleLarge)
        Text(
            "Open a source's popular and latest titles.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
        if (languages.isNotEmpty()) LanguageFilterPicker(languages, selectedLanguage) { selectedLanguage = it }
        if (sources.isEmpty()) {
            Text("No compatible sources are listed for this extension.", color = MaterialTheme.colorScheme.error)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleSources, key = { it.id }) { source ->
                    Card(Modifier.fillMaxWidth().clickable { onSource(pkg, source) }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SourceLogo(
                                url = null,
                                fallbackUrl = source.baseUrl,
                                name = source.name,
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(10.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(source.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOf(readerLanguageName(source.lang), source.baseUrl).filter(String::isNotBlank).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                painter = painterResource(R.drawable.arrow_forward),
                                contentDescription = null,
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

@Composable
private fun LanguageFilterPicker(
    languages: List<String>,
    selectedLanguage: String,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = languages.isNotEmpty()) {
            Text("Language: ${if (selectedLanguage == "all") "All" else readerLanguageName(selectedLanguage)}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("All languages") }, onClick = { onSelected("all"); expanded = false })
            languages.forEach { language ->
                DropdownMenuItem(
                    text = { Text(readerLanguageName(language)) },
                    onClick = { onSelected(language); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ExtensionError(message: String?) {
    if (message != null) {
        Text(
            message,
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun LinearLoading() {
    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
    }
}
