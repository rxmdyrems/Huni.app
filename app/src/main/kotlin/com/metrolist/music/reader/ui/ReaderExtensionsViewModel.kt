package com.metrolist.music.reader.ui

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.music.constants.ReaderMyListKey
import com.metrolist.music.data.engine.ExtensionRuntime
import com.metrolist.music.data.model.ExtensionMeta
import com.metrolist.music.data.model.ExtensionSourceMeta
import com.metrolist.music.data.model.RepoEntry
import com.metrolist.music.data.repository.ExtensionRepository
import com.metrolist.music.reader.ReaderMyListCodec
import com.metrolist.music.reader.ReaderMyListEntry
import com.metrolist.music.utils.NetworkConnectivityObserver
import com.metrolist.music.utils.dataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

enum class ReaderSourceListKind { POPULAR, LATEST, SEARCH }

data class ReaderAvailableSource(
    val packageName: String,
    val extensionName: String,
    val iconUrl: String?,
    val source: ExtensionSourceMeta,
)

fun readerStoryId(packageName: String, sourceId: Long, mangaUrl: String): String =
    "$packageName:$sourceId:$mangaUrl"

data class ReaderExtensionState(
    val installed: List<ExtensionMeta> = emptyList(),
    val catalog: List<ExtensionMeta> = emptyList(),
    val repos: List<RepoEntry> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val catalogQuery: String = "",
    val installingPkg: String? = null,
    val failedInstallPkg: String? = null,
    val selectedPackage: String? = null,
    val sources: List<ExtensionSourceMeta> = emptyList(),
    val selectedSourceId: Long? = null,
    val selectedSourceName: String? = null,
    val selectedExtensionName: String? = null,
    val selectedExtensionIcon: String? = null,
    val sourceReferer: String? = null,
    val popularMangas: List<SManga> = emptyList(),
    val latestMangas: List<SManga> = emptyList(),
    val popularLoading: Boolean = false,
    val latestLoading: Boolean = false,
    val popularError: String? = null,
    val latestError: String? = null,
    val popularPage: Int = 1,
    val latestPage: Int = 1,
    val popularHasNext: Boolean = false,
    val latestHasNext: Boolean = false,
    val listKind: ReaderSourceListKind = ReaderSourceListKind.POPULAR,
    val showAll: Boolean = false,
    val searchQuery: String = "",
    val searchMangas: List<SManga> = emptyList(),
    val searchLoading: Boolean = false,
    val searchError: String? = null,
    val searchPage: Int = 1,
    val searchHasNext: Boolean = false,
    val selectedGenre: String? = null,
    val selectedManga: SManga? = null,
    val details: SManga? = null,
    val chapters: List<SChapter> = emptyList(),
    val detailsLoading: Boolean = false,
    val detailsError: String? = null,
    val myListIds: Set<String> = emptySet(),
    val availableSources: List<ReaderAvailableSource> = emptyList(),
    val availableSourcesLoading: Boolean = false,
    val matchSource: ReaderAvailableSource? = null,
    val matchWrongTitle: Boolean = false,
    val matchQuery: String = "",
    val matchResults: List<SManga> = emptyList(),
    val matchLoading: Boolean = false,
    val matchError: String? = null,
    val offline: Boolean = false,
)

@HiltViewModel
class ReaderExtensionsViewModel @Inject constructor(application: Application) : AndroidViewModel(application) {
    private val repository = ExtensionRepository(application.filesDir)
    private val runtime = ExtensionRuntime(application.applicationContext)
    private val connectivityObserver = NetworkConnectivityObserver(application.applicationContext)
    private val mutableState = MutableStateFlow(ReaderExtensionState())
    val state = mutableState.asStateFlow()
    private var catalogueGeneration = 0

    init {
        refreshInstalledAndRepos()
        refreshCatalog()
        observeMyList()
        observeConnectivity()
    }

    private fun observeMyList() {
        viewModelScope.launch {
            getApplication<Application>().dataStore.data
                .map { preferences -> ReaderMyListCodec.decode(preferences[ReaderMyListKey]) }
                .map { entries -> entries.map { it.storyId }.toSet() }
                .distinctUntilChanged()
                .collect { ids -> mutableState.update { it.copy(myListIds = ids) } }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityObserver.networkStatus.collect { connected ->
                mutableState.update { it.copy(offline = !connected) }
            }
        }
    }

    fun refreshInstalledAndRepos() {
        mutableState.update {
            it.copy(
                installed = repository.getInstalled(),
                repos = repository.getRepos(),
            )
        }
    }

    fun refreshCatalog() {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val repos = withContext(Dispatchers.IO) { repository.getRepos() }
            val items = mutableListOf<ExtensionMeta>()
            var failed = repos.isEmpty()
            for (repo in repos) {
                val result = repository.fetchCatalog(repo.url)
                result.fold(
                    onSuccess = { items += it },
                    onFailure = { failed = true },
                )
            }
            mutableState.update {
                it.copy(
                    loading = false,
                    repos = repos,
                    catalog = items.distinctBy { it.pkg }.sortedBy { meta -> meta.name.lowercase() },
                    error = if (failed && items.isEmpty()) "Failed to load extensions. Check your connection and try again." else null,
                )
            }
        }
    }

    fun setCatalogQuery(query: String) {
        mutableState.update { it.copy(catalogQuery = query) }
    }

    fun addRepo(url: String, label: String) {
        runRepoChange { repository.addRepo(url, label) }
    }

    fun removeRepo(url: String) {
        runRepoChange { repository.removeRepo(url) }
    }

    fun updateRepo(url: String, newUrl: String, label: String) {
        runRepoChange { repository.updateRepo(url, newUrl, label) }
    }

    private fun runRepoChange(change: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching(change).onFailure { showError("Could not update repositories.") }
            refreshInstalledAndRepos()
            refreshCatalog()
        }
    }

    fun install(meta: ExtensionMeta) {
        if (mutableState.value.installingPkg == meta.pkg) return
        mutableState.update {
            it.copy(loading = true, installingPkg = meta.pkg, failedInstallPkg = null, error = null)
        }
        viewModelScope.launch {
            val apk = try {
                repository.downloadExtension(meta)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(
                        loading = false,
                        installingPkg = null,
                        failedInstallPkg = meta.pkg,
                        error = if (!connectivityObserver.isCurrentlyConnected()) {
                            "You're offline. Connect to the internet and try again."
                        } else {
                            "Download failed. Check your connection and try again."
                        },
                    )
                }
                return@launch
            }
            try {
                // The runtime caches sources by package. Invalidate that cache before
                // loading a replacement APK, otherwise an update silently keeps using
                // the old DEX and old MangaDex chapter behavior.
                runtime.remove(meta.pkg)
                withContext(Dispatchers.IO) { runtime.loadSources(apk, meta.pkg) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: LinkageError) {
                handleInstallLoadFailure(meta, error)
                return@launch
            } catch (error: Exception) {
                handleInstallLoadFailure(meta, error)
                return@launch
            }

            try {
                withContext(Dispatchers.IO) { repository.markInstalled(meta) }
                mutableState.update {
                    it.copy(
                        loading = false,
                        installingPkg = null,
                        failedInstallPkg = null,
                        installed = withContext(Dispatchers.IO) { repository.getInstalled() },
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                runtime.remove(meta.pkg)
                Timber.e(error, "Could not save installed reader extension %s", meta.pkg)
                showError("Extension loaded, but Huni couldn't save it. The downloaded APK was kept; retry the install.")
                mutableState.update { it.copy(installingPkg = null, failedInstallPkg = meta.pkg) }
            }
        }
    }

    private fun handleInstallLoadFailure(meta: ExtensionMeta, error: Throwable) {
        runtime.remove(meta.pkg)
        Timber.e(error, "Could not load reader extension %s", meta.pkg)
        showError(installFailureMessage(error))
        mutableState.update { it.copy(installingPkg = null, failedInstallPkg = meta.pkg) }
    }

    private fun installFailureMessage(error: Throwable): String {
        val chain = generateSequence(error) { it.cause }.toList()
        val message = chain.joinToString(" ") { it.message.orEmpty() }
        val missingClass = chain.firstNotNullOfOrNull { cause ->
            when (cause) {
                is ClassNotFoundException -> cause.message
                is NoClassDefFoundError -> cause.message
                else -> null
            }
        }?.let { raw ->
            Regex("L([^;]+);").find(raw)?.groupValues?.get(1)?.replace('/', '.') ?: raw
        }
        return when {
            missingClass != null -> "Missing extension runtime class: ${missingClass.take(160)}"
            message.contains("package does not match", ignoreCase = true) ->
                "Downloaded APK package does not match the repository entry."
            message.contains("source", ignoreCase = true) && message.contains("declare", ignoreCase = true) ->
                "Extension does not declare a supported reader source."
            else -> "Could not load extension: ${error.message?.takeIf(String::isNotBlank) ?: "unknown error"}"
        }
    }

    fun retryInstall(pkg: String) {
        mutableState.value.catalog.firstOrNull { it.pkg == pkg }?.let(::install)
    }

    fun remove(pkg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.removeExtension(pkg) }
                .onSuccess {
                    runtime.remove(pkg)
                    val removedSelected = mutableState.value.selectedPackage == pkg
                    if (removedSelected) catalogueGeneration++
                    mutableState.update {
                        it.copy(
                            installed = repository.getInstalled(),
                            selectedPackage = it.selectedPackage.takeUnless { selected -> selected == pkg },
                            sources = if (removedSelected) emptyList() else it.sources,
                            selectedSourceId = if (removedSelected) null else it.selectedSourceId,
                            selectedSourceName = if (removedSelected) null else it.selectedSourceName,
                            selectedExtensionName = if (removedSelected) null else it.selectedExtensionName,
                            selectedExtensionIcon = if (removedSelected) null else it.selectedExtensionIcon,
                            popularMangas = if (removedSelected) emptyList() else it.popularMangas,
                            latestMangas = if (removedSelected) emptyList() else it.latestMangas,
                            selectedManga = if (removedSelected) null else it.selectedManga,
                            details = if (removedSelected) null else it.details,
                            chapters = if (removedSelected) emptyList() else it.chapters,
                            availableSources = it.availableSources.filterNot { source -> source.packageName == pkg },
                        )
                    }
                }
                .onFailure { showError("Could not uninstall extension.") }
        }
    }

    fun selectInstalled(pkg: String) {
        val extension = mutableState.value.installed.firstOrNull { it.pkg == pkg }
        if (extension == null) return showError("Extension is not installed.")
        catalogueGeneration++
        mutableState.update {
            it.copy(
                selectedPackage = pkg,
                sources = emptyList(),
                selectedSourceId = null,
                selectedSourceName = null,
                selectedExtensionName = extension.name,
                selectedExtensionIcon = extension.iconUrl.takeIf(String::isNotBlank),
                popularMangas = emptyList(),
                latestMangas = emptyList(),
                popularError = null,
                latestError = null,
                selectedManga = null,
                details = null,
                chapters = emptyList(),
                detailsError = null,
                loading = true,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val actualSources = withContext(Dispatchers.IO) {
                    runtime.loadSources(repository.apkFile(pkg), pkg)
                }.map { source ->
                    ExtensionSourceMeta(
                        name = source.name,
                        lang = source.lang,
                        id = source.id.toString(),
                        baseUrl = source.baseUrl,
                    )
                }
                if (mutableState.value.selectedPackage == pkg) {
                    mutableState.update { it.copy(sources = actualSources, loading = false, error = null) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                mutableState.update { it.copy(loading = false) }
                showError(sourceError(error))
            }
        }
    }

    fun selectSource(pkg: String, source: ExtensionSourceMeta) {
        val sourceId = source.id.toLongOrNull()
        if (sourceId == null) return showError("Extension source ID is invalid. Refresh the repository and retry.")
        val extension = mutableState.value.installed.firstOrNull { it.pkg == pkg }
        catalogueGeneration++
        mutableState.update {
            it.copy(
                selectedPackage = pkg,
                selectedSourceId = sourceId,
                selectedSourceName = source.name,
                selectedExtensionName = extension?.name ?: it.selectedExtensionName,
                selectedExtensionIcon = extension?.iconUrl?.takeIf(String::isNotBlank) ?: it.selectedExtensionIcon,
                sourceReferer = source.baseUrl.takeIf(String::isNotBlank),
                popularMangas = emptyList(),
                latestMangas = emptyList(),
                popularError = null,
                latestError = null,
                popularPage = 1,
                latestPage = 1,
                popularHasNext = false,
                latestHasNext = false,
                listKind = ReaderSourceListKind.POPULAR,
                showAll = false,
                searchQuery = "",
                searchMangas = emptyList(),
                searchError = null,
                searchLoading = false,
                selectedGenre = null,
                selectedManga = null,
                details = null,
                chapters = emptyList(),
                detailsError = null,
                loading = false,
                error = null,
            )
        }
        loadPopular(reset = true)
        loadLatest(reset = true)
    }

    fun backToSources() {
        catalogueGeneration++
        mutableState.update {
            it.copy(
                selectedSourceId = null,
                selectedSourceName = null,
                popularMangas = emptyList(),
                latestMangas = emptyList(),
                popularError = null,
                latestError = null,
                popularLoading = false,
                latestLoading = false,
                listKind = ReaderSourceListKind.POPULAR,
                showAll = false,
                searchQuery = "",
                searchMangas = emptyList(),
                searchError = null,
                searchLoading = false,
                selectedGenre = null,
                selectedManga = null,
                details = null,
                chapters = emptyList(),
                detailsError = null,
                matchSource = null,
                matchResults = emptyList(),
                matchError = null,
                error = null,
            )
        }
    }

    fun backToExtensions() {
        catalogueGeneration++
        mutableState.update {
            it.copy(
                selectedPackage = null,
                sources = emptyList(),
                selectedSourceId = null,
                selectedSourceName = null,
                selectedExtensionName = null,
                selectedExtensionIcon = null,
                popularMangas = emptyList(),
                latestMangas = emptyList(),
                selectedManga = null,
                details = null,
                chapters = emptyList(),
                error = null,
                loading = false,
            )
        }
    }

    private fun loadPopular(reset: Boolean) {
        val pkg = mutableState.value.selectedPackage ?: return
        val sourceId = mutableState.value.selectedSourceId ?: return
        val page = if (reset) 1 else mutableState.value.popularPage + 1
        if (!reset && mutableState.value.popularLoading) return
        val generation = catalogueGeneration
        mutableState.update { it.copy(popularLoading = true, popularError = null) }
        viewModelScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) { repository.apkFile(pkg) }
                val result = runtime.fetchPopular(apkFile, pkg, sourceId, page)
                if (generation != catalogueGeneration) return@launch
                mutableState.update { current ->
                    current.copy(
                        popularLoading = false,
                        popularMangas = if (reset) result.mangas else current.popularMangas + result.mangas,
                        popularPage = page,
                        popularHasNext = result.hasNextPage,
                        popularError = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation != catalogueGeneration) return@launch
                mutableState.update { it.copy(popularLoading = false, popularError = sourceError(error)) }
            }
        }
    }

    private fun loadLatest(reset: Boolean) {
        val pkg = mutableState.value.selectedPackage ?: return
        val sourceId = mutableState.value.selectedSourceId ?: return
        val page = if (reset) 1 else mutableState.value.latestPage + 1
        if (!reset && mutableState.value.latestLoading) return
        val generation = catalogueGeneration
        mutableState.update { it.copy(latestLoading = true, latestError = null) }
        viewModelScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) { repository.apkFile(pkg) }
                val result = runtime.fetchLatest(apkFile, pkg, sourceId, page)
                if (generation != catalogueGeneration) return@launch
                mutableState.update { current ->
                    current.copy(
                        latestLoading = false,
                        latestMangas = if (reset) result.mangas else current.latestMangas + result.mangas,
                        latestPage = page,
                        latestHasNext = result.hasNextPage,
                        latestError = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation != catalogueGeneration) return@launch
                mutableState.update { it.copy(latestLoading = false, latestError = sourceError(error)) }
            }
        }
    }

    fun refreshSourceCatalogue() {
        loadPopular(reset = true)
        loadLatest(reset = true)
    }

    fun openList(kind: ReaderSourceListKind) {
        mutableState.update {
            it.copy(
                listKind = kind,
                showAll = true,
                selectedGenre = null,
                searchQuery = if (kind == ReaderSourceListKind.SEARCH) it.searchQuery else "",
            )
        }
    }

    fun backToSourceHome() {
        mutableState.update {
            it.copy(
                showAll = false,
                listKind = ReaderSourceListKind.POPULAR,
                selectedGenre = null,
                searchQuery = "",
                searchMangas = emptyList(),
                searchError = null,
                searchLoading = false,
            )
        }
    }

    fun setSearchQuery(query: String) {
        mutableState.update { it.copy(searchQuery = query) }
    }

    fun search(query: String = mutableState.value.searchQuery, append: Boolean = false) {
        val trimmed = query.trim()
        val pkg = mutableState.value.selectedPackage ?: return
        val sourceId = mutableState.value.selectedSourceId ?: return
        if (trimmed.isBlank()) {
            backToSourceHome()
            return
        }
        val page = if (append) mutableState.value.searchPage + 1 else 1
        if (append && (mutableState.value.searchLoading || !mutableState.value.searchHasNext)) return
        val generation = catalogueGeneration
        mutableState.update {
            it.copy(
                searchQuery = trimmed,
                listKind = ReaderSourceListKind.SEARCH,
                showAll = true,
                selectedGenre = null,
                searchLoading = true,
                searchError = null,
                searchPage = page,
            )
        }
        viewModelScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) { repository.apkFile(pkg) }
                val result = runtime.fetchSearch(apkFile, pkg, sourceId, trimmed, page)
                if (generation != catalogueGeneration) return@launch
                mutableState.update { current ->
                    current.copy(
                        searchLoading = false,
                        searchMangas = if (append) current.searchMangas + result.mangas else result.mangas,
                        searchPage = page,
                        searchHasNext = result.hasNextPage,
                        searchError = if (result.mangas.isEmpty() && !append) "No titles found for \"$trimmed\"." else null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation != catalogueGeneration) return@launch
                mutableState.update {
                    it.copy(
                        searchLoading = false,
                        searchMangas = if (append) it.searchMangas else emptyList(),
                        searchError = sourceError(error),
                    )
                }
            }
        }
    }

    fun clearSearch() {
        mutableState.update { it.copy(searchQuery = "") }
        backToSourceHome()
    }

    fun setGenre(genre: String?) {
        mutableState.update { it.copy(selectedGenre = genre) }
    }

    fun toggleGenre(genre: String?) {
        mutableState.update { current ->
            val next = if (genre != null && current.selectedGenre.equals(genre, ignoreCase = true)) null else genre
            if (next == null) {
                current.copy(
                    selectedGenre = null,
                    showAll = if (current.listKind == ReaderSourceListKind.SEARCH) current.showAll else false,
                )
            } else {
                current.copy(
                    selectedGenre = next,
                    showAll = true,
                    listKind = ReaderSourceListKind.POPULAR,
                    searchQuery = "",
                    searchMangas = emptyList(),
                    searchError = null,
                    searchLoading = false,
                )
            }
        }
    }

    fun loadMoreAll() {
        if (mutableState.value.popularHasNext) loadPopular(reset = false)
        if (mutableState.value.latestHasNext) loadLatest(reset = false)
    }

    fun loadMore() {
        when (mutableState.value.listKind) {
            ReaderSourceListKind.POPULAR -> if (mutableState.value.popularHasNext) loadPopular(reset = false)
            ReaderSourceListKind.LATEST -> if (mutableState.value.latestHasNext) loadLatest(reset = false)
            ReaderSourceListKind.SEARCH -> if (mutableState.value.searchHasNext) search(append = true)
        }
    }

    fun openManga(manga: SManga) {
        val selection = selection() ?: return
        val sourceId = mutableState.value.selectedSourceId ?: return showError("Extension source is unavailable.")
        val generation = catalogueGeneration
        mutableState.update {
            it.copy(
                selectedManga = manga,
                details = null,
                chapters = emptyList(),
                detailsLoading = true,
                detailsError = null,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) { repository.apkFile(selection.first.pkg) }
                val details = runtime.fetchDetails(apkFile, selection.first.pkg, sourceId, manga)
                val chapters = runtime.fetchChapters(apkFile, selection.first.pkg, sourceId, details)
                if (generation != catalogueGeneration) return@launch
                if (mutableState.value.selectedManga?.url != manga.url) return@launch
                mutableState.update {
                    it.copy(
                        detailsLoading = false,
                        details = details,
                        chapters = chapters,
                        detailsError = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (generation != catalogueGeneration) return@launch
                mutableState.update {
                    it.copy(
                        detailsLoading = false,
                        detailsError = sourceError(error),
                    )
                }
            }
        }
    }

    fun retryDetails() {
        mutableState.value.selectedManga?.let(::openManga)
    }

    fun backToResults() {
        mutableState.update {
            it.copy(
                selectedManga = null,
                details = null,
                chapters = emptyList(),
                detailsLoading = false,
                detailsError = null,
                matchSource = null,
                matchResults = emptyList(),
                matchError = null,
            )
        }
    }

    fun loadAvailableSources(force: Boolean = false) {
        if (mutableState.value.availableSourcesLoading) return
        if (!force && mutableState.value.availableSources.isNotEmpty()) return
        mutableState.update { it.copy(availableSourcesLoading = true) }
        viewModelScope.launch {
            val installed = withContext(Dispatchers.IO) { repository.getInstalled() }
            val loaded = mutableListOf<ReaderAvailableSource>()
            installed.forEach { meta ->
                val sources = runCatching {
                    withContext(Dispatchers.IO) { runtime.loadSources(repository.apkFile(meta.pkg), meta.pkg) }
                }.getOrNull().orEmpty()
                sources.forEach { source ->
                    loaded += ReaderAvailableSource(
                        packageName = meta.pkg,
                        extensionName = meta.name,
                        iconUrl = meta.iconUrl.takeIf(String::isNotBlank),
                        source = ExtensionSourceMeta(
                            name = source.name,
                            lang = source.lang,
                            id = source.id.toString(),
                            baseUrl = source.baseUrl,
                        ),
                    )
                }
            }
            mutableState.update {
                it.copy(
                    availableSourcesLoading = false,
                    availableSources = loaded,
                    installed = installed,
                )
            }
        }
    }

    fun currentAvailableSource(): ReaderAvailableSource? {
        val current = mutableState.value
        val pkg = current.selectedPackage ?: return null
        val sourceId = current.selectedSourceId ?: return null
        return ReaderAvailableSource(
            packageName = pkg,
            extensionName = current.selectedExtensionName ?: pkg,
            iconUrl = current.selectedExtensionIcon,
            source = ExtensionSourceMeta(
                name = current.selectedSourceName ?: "Source",
                lang = "",
                id = sourceId.toString(),
                baseUrl = current.sourceReferer.orEmpty(),
            ),
        )
    }

    fun findTitleOnSource(source: ReaderAvailableSource, query: String, wrongTitle: Boolean) {
        val sourceId = source.source.id.toLongOrNull() ?: return showError("Extension source ID is invalid.")
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        mutableState.update {
            it.copy(
                matchSource = source,
                matchWrongTitle = wrongTitle,
                matchQuery = trimmed,
                matchResults = emptyList(),
                matchLoading = true,
                matchError = null,
            )
        }
        viewModelScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) { repository.apkFile(source.packageName) }
                val result = runtime.fetchSearch(apkFile, source.packageName, sourceId, trimmed, 1)
                if (mutableState.value.matchSource != source) return@launch
                mutableState.update {
                    it.copy(
                        matchLoading = false,
                        matchResults = result.mangas,
                        matchError = if (result.mangas.isEmpty()) "No titles found on ${source.source.name}. Try a shorter title." else null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (mutableState.value.matchSource != source) return@launch
                mutableState.update { it.copy(matchLoading = false, matchError = sourceError(error)) }
            }
        }
    }

    fun applyMatch(manga: SManga) {
        val current = mutableState.value
        val match = current.matchSource ?: return
        val wrongTitle = current.matchWrongTitle
        if (!wrongTitle) {
            val sourceId = match.source.id.toLongOrNull() ?: return showError("Extension source ID is invalid.")
            catalogueGeneration++
            mutableState.update {
                it.copy(
                    selectedPackage = match.packageName,
                    selectedSourceId = sourceId,
                    selectedSourceName = match.source.name,
                    selectedExtensionName = match.extensionName,
                    selectedExtensionIcon = match.iconUrl,
                    sourceReferer = match.source.baseUrl.takeIf(String::isNotBlank),
                    popularMangas = emptyList(),
                    latestMangas = emptyList(),
                    popularError = null,
                    latestError = null,
                    popularPage = 1,
                    latestPage = 1,
                    popularHasNext = false,
                    latestHasNext = false,
                    listKind = ReaderSourceListKind.POPULAR,
                    showAll = false,
                    searchQuery = "",
                    searchMangas = emptyList(),
                    searchError = null,
                    selectedGenre = null,
                )
            }
        }
        mutableState.update {
            it.copy(
                matchSource = null,
                matchWrongTitle = false,
                matchQuery = "",
                matchResults = emptyList(),
                matchLoading = false,
                matchError = null,
            )
        }
        openManga(manga)
    }

    fun setMatchQuery(query: String) {
        mutableState.update { it.copy(matchQuery = query) }
    }

    fun dismissMatch() {
        mutableState.update {
            it.copy(
                matchSource = null,
                matchWrongTitle = false,
                matchQuery = "",
                matchResults = emptyList(),
                matchLoading = false,
                matchError = null,
            )
        }
    }

    fun storyIdFor(manga: SManga): String? {
        val current = mutableState.value
        val pkg = current.selectedPackage ?: return null
        val sourceId = current.selectedSourceId ?: return null
        return readerStoryId(pkg, sourceId, manga.url)
    }

    fun isInMyList(manga: SManga): Boolean {
        val storyId = storyIdFor(manga) ?: return false
        return storyId in mutableState.value.myListIds
    }

    fun toggleMyList(manga: SManga) {
        val current = mutableState.value
        val pkg = current.selectedPackage ?: return showError("Extension source is unavailable.")
        val sourceId = current.selectedSourceId ?: return showError("Extension source is unavailable.")
        val storyId = readerStoryId(pkg, sourceId, manga.url)
        val adding = storyId !in current.myListIds
        val entry = ReaderMyListEntry(
            storyId = storyId,
            packageName = pkg,
            sourceId = sourceId,
            mangaUrl = manga.url,
            title = manga.title,
            coverUrl = manga.thumbnail_url?.takeIf(String::isNotBlank),
            referer = current.sourceReferer,
            author = manga.author?.takeIf(String::isNotBlank),
            genres = manga.genre?.takeIf(String::isNotBlank),
        )
        mutableState.update {
            it.copy(myListIds = if (adding) it.myListIds + storyId else it.myListIds - storyId)
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().dataStore.edit { preferences ->
                    val entries = ReaderMyListCodec.decode(preferences[ReaderMyListKey])
                        .associateBy { it.storyId }
                        .toMutableMap()
                    if (adding) entries[storyId] = entry else entries.remove(storyId)
                    preferences[ReaderMyListKey] = ReaderMyListCodec.encode(entries.values)
                }
            }.onFailure {
                mutableState.update {
                    it.copy(myListIds = if (adding) it.myListIds - storyId else it.myListIds + storyId)
                }
                showError("Couldn't update My List. Please try again.")
            }
        }
    }

    suspend fun pages(chapter: SChapter): List<String> {
        val selection = selection() ?: throw IllegalStateException("Extension source is unavailable.")
        val sourceId = mutableState.value.selectedSourceId ?: throw IllegalStateException("Extension source is unavailable.")
        mutableState.update { it.copy(loading = true, error = null) }
        return try {
            val apkFile = withContext(Dispatchers.IO) { repository.apkFile(selection.first.pkg) }
            val resolved = runtime.fetchPages(apkFile, selection.first.pkg, sourceId, chapter)
                .mapNotNull { it.imageUrl?.takeIf(String::isNotBlank) ?: it.url.takeIf(String::isNotBlank) }
                .filter { it.startsWith("https://") || it.startsWith("http://") }
            mutableState.update { it.copy(loading = false) }
            if (resolved.isEmpty()) throw IllegalStateException("Source unavailable.")
            resolved
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            val message = sourceError(error)
            mutableState.update { it.copy(loading = false, error = message) }
            throw IllegalStateException(message, error)
        }
    }

    fun showError(message: String) {
        mutableState.update {
            it.copy(loading = false, error = message.ifBlank { "Source may be broken. Try updating." })
        }
    }

    fun clearError() {
        mutableState.update { it.copy(error = null) }
    }

    private fun selection(): Pair<ExtensionMeta, Long>? {
        val state = mutableState.value
        val pkg = state.selectedPackage ?: return null.also { showError("Choose an installed extension first.") }
        val id = state.selectedSourceId ?: return null.also { showError("Choose a source first.") }
        val meta = state.installed.firstOrNull { it.pkg == pkg }
            ?: return null.also { showError("Extension is not installed.") }
        return meta to id
    }

    private fun sourceError(error: Throwable): String {
        if (!connectivityObserver.isCurrentlyConnected()) {
            return "You're offline. Connect to the internet and try again."
        }
        val chain = generateSequence(error) { it.cause }.toList()
        val message = chain.joinToString(" ") { it.message.orEmpty() }
        val diagnostic = chain.take(2).joinToString(" <- ") { cause ->
            "${cause::class.java.simpleName}: ${cause.message.orEmpty().take(140)}"
        }
        return when {
            chain.any { it is ClassNotFoundException || it is NoClassDefFoundError } ->
                "This source needs an update. Refresh repositories and update the extension.\n$diagnostic"
            message.contains("HTTP", ignoreCase = true) ||
                message.contains("Unable to resolve host", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true) ||
                message.contains("Failed to connect", ignoreCase = true) ->
                "Could not reach this source. Check your connection and try again."
            else -> "This source may be broken. Try updating the extension.\n$diagnostic"
        }
    }

    override fun onCleared() {
        connectivityObserver.unregister()
        runtime.close()
        repository.close()
        super.onCleared()
    }
}
