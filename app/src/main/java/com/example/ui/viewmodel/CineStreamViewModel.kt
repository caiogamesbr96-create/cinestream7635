package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AddonInstallState
import com.example.data.model.AdvancedFilterState
import com.example.data.model.CINEMETA_MANIFEST_URL
import com.example.data.model.CatalogDescriptor
import com.example.data.model.CatalogSection
import com.example.data.model.DEFAULT_GITHUB_VERSION_JSON_URL
import com.example.data.model.DetailUiState
import com.example.data.model.HomeFilter
import com.example.data.model.InstalledAddon
import com.example.data.model.MetaItem
import com.example.data.model.OPENSUBTITLES_MANIFEST_URL
import com.example.data.model.P2pBufferState
import com.example.data.model.ResolvedStream
import com.example.data.model.StreamsUiState
import com.example.data.model.SubtitleTrack
import com.example.data.model.SubtitlesUiState
import com.example.data.model.ThemePreferences
import com.example.data.model.TypeFilterOption
import com.example.data.model.VideoEpisode
import com.example.data.network.StremioApiClient
import com.example.data.p2p.NativeTorrentStreamer
import com.example.data.repository.AddonStorageRepository
import com.example.ui.i18n.AppLanguage
import android.content.Context
import com.example.data.download.OfflineDownloadManager
import com.example.data.firebase.CloudSyncRepository
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.firebase.TvPairingRepository
import com.example.data.firebase.TvPairingSnapshot
import com.example.data.model.AuthSessionMode
import com.example.data.model.ContinueWatchingEntry
import com.example.data.model.DownloadedItem
import com.example.data.model.FavoriteItem
import com.example.data.model.GitHubUpdateState
import com.example.data.model.AddonConnectionTestState
import com.example.data.model.FENIX_FLIX_MANIFEST_URL
import com.example.data.model.KING_CINE_MANIFEST_URL
import com.example.data.model.KYDRA_WEB_MANIFEST_URL
import com.example.data.model.LEGACY_KING_CINE_MANIFEST_URLS
import com.example.data.model.MAX_CONTINUE_WATCHING
import com.example.data.model.MAX_FAVORITES
import com.example.data.model.MAX_PROFILES
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.StorageBreakdown
import com.example.data.model.TrailerInfo
import com.example.data.model.ViewingProfile
import com.example.data.model.isAdultContentMeta
import com.example.data.model.isFeaturedBrAddon
import com.example.data.model.isFenixFlixAddon
import com.example.data.model.isKingCineAddon
import com.example.data.model.isKydraWebAddon
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.example.BuildConfig
import java.net.SocketTimeoutException

data class TrailerModalData(
    val mediaTitle: String,
    val trailer: TrailerInfo,
)

data class CineStreamUiState(
    val addons: List<InstalledAddon> = emptyList(),
    val activeFilter: HomeFilter = HomeFilter.HOME,
    val advancedFilters: AdvancedFilterState = AdvancedFilterState(),
    val isFiltersPanelOpen: Boolean = false,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isSearching: Boolean = false,
    val searchResults: List<MetaItem> = emptyList(),
    val searchError: String? = null,
    val catalogSections: List<CatalogSection> = emptyList(),
    val featuredItem: MetaItem? = null,
    val heroItems: List<MetaItem> = emptyList(),
    val isAddonManagerOpen: Boolean = false,
    val addonInstallState: AddonInstallState = AddonInstallState.Idle,
    val addonConnectionTests: Map<String, AddonConnectionTestState> = emptyMap(),
    val addonWarningMessage: String? = null,
    val detailState: DetailUiState = DetailUiState.Idle,
    val isShowingSourcesScreen: Boolean = false,
    val selectedSeason: Int = 1,
    val selectedEpisodeId: String? = null,
    val streamsState: StreamsUiState = StreamsUiState.Idle,
    val subtitlesState: SubtitlesUiState = SubtitlesUiState.Idle,
    val selectedSubtitle: SubtitleTrack? = null,
    val activePlayerStream: ResolvedStream? = null,
    val activePlayerSubtitle: SubtitleTrack? = null,
    val activePlayerTitle: String = "",
    val activePlayerMeta: MetaItem? = null,
    val activePlayerEpisode: VideoEpisode? = null,
    val activePlayerInitialSeekMs: Long = 0L,
    val isPlayerMinimized: Boolean = false,
    val trailerToPlay: TrailerModalData? = null,
    val hasLoadedInitialAddons: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val useCorsProxy: Boolean = false,
    val corsProxyPrefix: String = "",
    val themePreferences: ThemePreferences = ThemePreferences(),
    val language: AppLanguage = AppLanguage.PT_BR,
    // Auth, Cloud Sync & Profiles
    val authMode: AuthSessionMode = AuthSessionMode.UNDECIDED,
    val isAuthLoading: Boolean = false,
    val authErrorMessage: String? = null,
    val showFirebaseNoticeDialog: Boolean = false,
    val accountUid: String? = null,
    val accountEmail: String? = null,
    val showGuestCautionModal: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val isCloudSynced: Boolean = false,
    val lastCloudSyncAtMs: Long? = null,
    val cloudSyncMessage: String? = null,
    val profiles: List<ViewingProfile> = emptyList(),
    val activeProfileId: String = "profile_main",
    val isProfilePickerVisible: Boolean = false,
    // Offline Downloads, Advanced Settings, Parental PIN, Backup & GitHub Updates
    val downloads: List<DownloadedItem> = emptyList(),
    val advancedSettings: PlayerAdvancedSettings = PlayerAdvancedSettings(),
    val storageBreakdown: StorageBreakdown = StorageBreakdown(),
    val cacheClearMessage: String? = null,
    val backupStatusMessage: String? = null,
    val githubRepoSlug: String = DEFAULT_GITHUB_VERSION_JSON_URL,
    val githubUpdateState: GitHubUpdateState = GitHubUpdateState.Idle,
    val showGitHubUpdateModal: Boolean = false,
    val isParentalUnlockedForSession: Boolean = false,
    val pendingPinForAddons: Boolean = false,
    val parentalPinError: String? = null,
    // TV QR Code Pairing
    val tvPairingCode: String? = null,
    val tvPairingStatusMessage: String? = null,
    val isTvPairingLoading: Boolean = false,
    val tvPairingError: String? = null,
    val pendingPairCodeFromLink: String? = null,
    val showManualPairTvDialog: Boolean = false,
    val isApprovingPair: Boolean = false,
    val pairApprovalMessage: String? = null,
    val pairApprovalError: String? = null,
) {
    val activeAddonCount: Int get() = addons.count { it.isEnabled }
    val activeDownloadsCount: Int
        get() = downloads.count {
            it.status == com.example.data.model.DownloadStatus.DOWNLOADING ||
                it.status == com.example.data.model.DownloadStatus.QUEUED
        }
    val isCinemetaInstalled: Boolean
        get() = addons.any { it.manifestUrl.equals(CINEMETA_MANIFEST_URL, ignoreCase = true) }
    val defaultAddonNames: Set<String>
        get() = addons.filter { it.isDefault }.map { it.manifest.name }.toSet()
    val activeProfile: ViewingProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
    val activeFavorites: List<FavoriteItem>
        get() = activeProfile?.favorites.orEmpty()
    val activeContinueWatching: List<ContinueWatchingEntry>
        get() = activeProfile?.continueWatching.orEmpty()

    fun isFavorite(meta: MetaItem): Boolean =
        activeFavorites.any { it.id == meta.id && it.type.equals(meta.type, ignoreCase = true) }
}

class CineStreamViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = StremioApiClient(application.applicationContext.cacheDir)
    private val storageRepository = AddonStorageRepository(application.applicationContext)
    private val downloadManager = OfflineDownloadManager(application.applicationContext, storageRepository)
    private val cloudSyncRepository = CloudSyncRepository(application.applicationContext)
    private val tvPairingRepository = TvPairingRepository(application.applicationContext)
    private val p2pEngine = NativeTorrentStreamer(application.applicationContext)
    val p2pBufferState: StateFlow<P2pBufferState> = p2pEngine.state

    private val _uiState = MutableStateFlow(CineStreamUiState())
    val uiState: StateFlow<CineStreamUiState> = _uiState.asStateFlow()

    private var catalogLoadJob: Job? = null
    private val loadMoreJobs = mutableMapOf<String, Job>()
    private var searchJob: Job? = null
    private var detailJob: Job? = null
    private var streamsJob: Job? = null
    private var subtitlesJob: Job? = null
    private var cloudSyncAppDataJob: Job? = null
    private val cloudSyncProfileJobs = mutableMapOf<String, Job>()
    private var cloudAppDataListenJob: Job? = null
    private var cloudVaultListenJob: Job? = null
    private val phoneBridgeListenJobs = mutableMapOf<String, Job>()
    private var activeTvSyncTokens: List<String> = emptyList()
    private var activePairedSyncToken: String? = null
    private var activeSyncVaultId: String? = null
    private var lastAppliedCloudUpdatedMs: Long = 0L
    private var lastPlaybackSyncKey: String? = null
    private var lastPlaybackSavedPosMs: Long = 0L
    private var tvPairingListenJob: Job? = null
    private var autoApproveAfterGoogleSignInCode: String? = null
    @Volatile private var isLiteModeActive: Boolean = false

    fun setLiteModeActive(active: Boolean) {
        isLiteModeActive = active
    }

    init {
        viewModelScope.launch {
            downloadManager.downloads.collect { list ->
                _uiState.update { it.copy(downloads = list) }
            }
        }
        viewModelScope.launch {
            val saved = storageRepository.loadAddons()
            val (proxyEnabled, proxyPrefix) = storageRepository.loadCorsProxySettings()
            val savedTheme = storageRepository.loadThemePreferences()
            val savedLanguage = storageRepository.loadLanguage()
            val savedProfiles = storageRepository.loadProfiles(savedTheme)
            val savedProfileId = storageRepository.loadActiveProfileId()
                ?.takeIf { id -> savedProfiles.any { it.id == id } }
                ?: savedProfiles.first().id
            val activeTheme = savedProfiles.firstOrNull { it.id == savedProfileId }?.themePreferences ?: savedTheme
            val savedAdvanced = storageRepository.loadAdvancedSettings()
            val savedRepoSlug = storageRepository.loadGitHubRepoSlug()
            val storageInfo = storageRepository.computeStorageBreakdown()

            apiClient.useCorsProxy = proxyEnabled
            apiClient.corsProxyPrefix = proxyPrefix

            val existingUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            val savedPairedTv = if (existingUser == null) storageRepository.loadPairedTvAccount() else null
            val initialAuthMode = when {
                existingUser != null -> AuthSessionMode.GOOGLE
                savedPairedTv != null -> AuthSessionMode.PAIRED_TV
                else -> AuthSessionMode.UNDECIDED
            }
            val initialUid = existingUser?.uid ?: savedPairedTv?.uid
            val initialEmail = when {
                existingUser != null -> existingUser.email ?: existingUser.displayName
                savedPairedTv != null -> savedPairedTv.email ?: savedPairedTv.displayName ?: "TV Pareada"
                else -> null
            }

            _uiState.update {
                it.copy(
                    addons = saved,
                    useCorsProxy = proxyEnabled,
                    corsProxyPrefix = proxyPrefix,
                    themePreferences = activeTheme,
                    language = savedLanguage,
                    profiles = savedProfiles,
                    activeProfileId = savedProfileId,
                    advancedSettings = savedAdvanced,
                    githubRepoSlug = savedRepoSlug,
                    storageBreakdown = storageInfo,
                    hasLoadedInitialAddons = true,
                    authMode = initialAuthMode,
                    accountUid = initialUid,
                    accountEmail = initialEmail,
                    isProfilePickerVisible = initialAuthMode != AuthSessionMode.UNDECIDED,
                )
            }
            activePairedSyncToken = savedPairedTv?.syncToken
            activeSyncVaultId = savedPairedTv?.syncId
            if (existingUser != null) {
                pullCloudDataForUser(existingUser.uid, migrateLocalIfCloudEmpty = true)
            } else if (savedPairedTv != null) {
                val vaultId = savedPairedTv.syncId
                val bridgeToken = savedPairedTv.syncToken
                if (!vaultId.isNullOrBlank()) {
                    pullAndObserveVaultForTv(vaultId, fallbackBridgeToken = bridgeToken)
                } else if (!bridgeToken.isNullOrBlank()) {
                    pullAndObserveBridgeForTv(bridgeToken)
                }
            }
            loadCatalogsForCurrentState()
            refreshDefaultAddonsIfPresent(saved)
            checkGitHubUpdates(savedRepoSlug, silent = true)
        }
    }

    private fun refreshDefaultAddonsIfPresent(currentAddons: List<InstalledAddon>) {
        val defaultUrls = listOf(
            FENIX_FLIX_MANIFEST_URL,
            KING_CINE_MANIFEST_URL,
            KYDRA_WEB_MANIFEST_URL,
            CINEMETA_MANIFEST_URL,
            OPENSUBTITLES_MANIFEST_URL,
        )
        defaultUrls.forEach { targetUrl ->
            val existing = currentAddons.firstOrNull {
                it.manifestUrl.equals(targetUrl, ignoreCase = true)
            } ?: return@forEach
            viewModelScope.launch {
                apiClient.fetchManifest(targetUrl).onSuccess { (normUrl, freshManifest) ->
                    var changed = false
                    var catalogChanged = false
                    var snapshotToSave: List<InstalledAddon> = emptyList()
                    _uiState.update { state ->
                        val updatedList = state.addons.map { addon ->
                            if (addon.manifestUrl.equals(existing.manifestUrl, ignoreCase = true)) {
                                val updatedAddon = addon.copy(
                                    manifestUrl = normUrl,
                                    baseUrl = apiClient.extractBaseUrl(normUrl),
                                    manifest = freshManifest,
                                )
                                if (updatedAddon != addon) changed = true
                                if (updatedAddon.manifest.catalogs != addon.manifest.catalogs) {
                                    catalogChanged = true
                                }
                                updatedAddon
                            } else {
                                addon
                            }
                        }
                        if (changed) {
                            snapshotToSave = updatedList
                            state.copy(addons = updatedList)
                        } else {
                            state
                        }
                    }
                    if (changed) {
                        storageRepository.saveAddons(snapshotToSave)
                        if (catalogChanged && _uiState.value.searchQuery.isBlank()) {
                            loadCatalogsForCurrentState(preserveExisting = true)
                        }
                    }
                }
            }
        }
    }

    fun setFilter(filter: HomeFilter) {
        if (_uiState.value.activeFilter == filter) return
        if (filter == HomeFilter.DOWNLOADS) {
            _uiState.update { it.copy(activeFilter = filter) }
            refreshStorageBreakdown()
            return
        }
        _uiState.update { current ->
            val syncedType = when (filter) {
                HomeFilter.MOVIES -> TypeFilterOption.MOVIE
                HomeFilter.SERIES -> TypeFilterOption.SERIES
                HomeFilter.ANIMES -> TypeFilterOption.ANIME
                HomeFilter.HOME, HomeFilter.FAN_MADE, HomeFilter.DOWNLOADS -> current.advancedFilters.typeFilter
                    .takeIf { filter == HomeFilter.FAN_MADE } ?: TypeFilterOption.ALL
            }
            val syncedFan = filter == HomeFilter.FAN_MADE
            current.copy(
                activeFilter = filter,
                advancedFilters = current.advancedFilters.copy(
                    typeFilter = syncedType,
                    fanMadeOnly = syncedFan,
                ),
            )
        }
        if (_uiState.value.searchQuery.isNotBlank()) {
            triggerSearch(_uiState.value.searchQuery, immediate = true)
        } else {
            loadCatalogsForCurrentState()
        }
    }

    fun toggleFiltersPanel() {
        _uiState.update { it.copy(isFiltersPanelOpen = !it.isFiltersPanelOpen) }
    }

    fun updateAdvancedFilters(transform: (AdvancedFilterState) -> AdvancedFilterState) {
        val oldState = _uiState.value
        val updatedFilters = transform(oldState.advancedFilters)
        val newHomeFilter = when {
            updatedFilters.fanMadeOnly -> HomeFilter.FAN_MADE
            updatedFilters.typeFilter == TypeFilterOption.MOVIE -> HomeFilter.MOVIES
            updatedFilters.typeFilter == TypeFilterOption.SERIES -> HomeFilter.SERIES
            updatedFilters.typeFilter == TypeFilterOption.ANIME -> HomeFilter.ANIMES
            else -> HomeFilter.HOME
        }
        val modeChanged = (oldState.activeFilter == HomeFilter.FAN_MADE) != (newHomeFilter == HomeFilter.FAN_MADE) ||
            oldState.advancedFilters.typeFilter != updatedFilters.typeFilter

        _uiState.update {
            it.copy(
                advancedFilters = updatedFilters,
                activeFilter = newHomeFilter,
            )
        }
        if (modeChanged) {
            if (_uiState.value.searchQuery.isNotBlank()) {
                triggerSearch(_uiState.value.searchQuery, immediate = true)
            } else {
                loadCatalogsForCurrentState()
            }
        }
    }

    fun clearAdvancedFilters() {
        _uiState.update {
            it.copy(
                advancedFilters = AdvancedFilterState(),
                activeFilter = HomeFilter.HOME,
            )
        }
        if (_uiState.value.searchQuery.isNotBlank()) {
            triggerSearch(_uiState.value.searchQuery, immediate = true)
        } else {
            loadCatalogsForCurrentState()
        }
    }

    fun toggleSearchActive(active: Boolean) {
        _uiState.update { state ->
            if (!active) {
                state.copy(
                    isSearchActive = false,
                    searchQuery = "",
                    searchResults = emptyList(),
                    searchError = null,
                    isSearching = false,
                )
            } else {
                state.copy(isSearchActive = true)
            }
        }
        if (!active) {
            searchJob?.cancel()
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearchActive = true) }
        if (query.trim().isEmpty()) {
            searchJob?.cancel()
            _uiState.update {
                it.copy(searchResults = emptyList(), isSearching = false, searchError = null)
            }
            return
        }
        triggerSearch(query, immediate = false)
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                isSearching = false,
                searchError = null,
            )
        }
    }

    private fun triggerSearch(rawQuery: String, immediate: Boolean) {
        val query = rawQuery.trim()
        if (query.length < 2) {
            searchJob?.cancel()
            _uiState.update { it.copy(isSearching = false, searchError = null) }
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (!immediate) delay(360L)
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            val filterType = _uiState.value.advancedFilters.typeFilter.typeKey
                ?: _uiState.value.activeFilter.typeKey
            val enabledAddons = _uiState.value.addons
                .filter { it.isEnabled }
                .sortedByDescending { isFeaturedBrAddon(it) }
            val searchTargets = enabledAddons.flatMap { addon ->
                addon.manifest.catalogs
                    .filter { cat ->
                        cat.supportsSearch() && (filterType == null || cat.type.equals(filterType, ignoreCase = true))
                    }
                    .distinctBy { it.type.lowercase() }
                    .map { cat -> addon to cat }
            }

            if (searchTargets.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = emptyList(),
                        searchError = "No active addon supports search for this filter.",
                    )
                }
                return@launch
            }

            val outcomes = coroutineScope {
                searchTargets.map { (addon, cat) ->
                    async {
                        runCatching {
                            withTimeoutOrNull(20_000L) {
                                apiClient.fetchCatalog(
                                    baseUrl = addon.baseUrl,
                                    type = cat.type,
                                    catalogId = cat.id,
                                    searchQuery = query,
                                    sourceAddonName = addon.manifest.name,
                                )
                            } ?: Result.failure(SocketTimeoutException("Tempo esgotado em ${addon.manifest.name}"))
                        }.getOrElse { Result.failure(it) }
                    }
                }.awaitAll()
            }

            val merged = linkedMapOf<String, MetaItem>()
            var lastError: String? = null
            var anySuccess = false
            for (res in outcomes) {
                res.onSuccess { items ->
                    anySuccess = true
                    items.forEach { item ->
                        merged.putIfAbsent("${item.type}:${item.id}", item)
                    }
                }.onFailure { err ->
                    lastError = err.message
                }
            }

            _uiState.update {
                val hideAdult = it.advancedSettings.isParentalPinEnabled &&
                    it.advancedSettings.lockAdultContent &&
                    !it.isParentalUnlockedForSession
                val finalResults = merged.values.toList().let { list ->
                    if (hideAdult) list.filterNot(::isAdultContentMeta) else list
                }
                it.copy(
                    isSearching = false,
                    searchResults = finalResults,
                    searchError = if (!anySuccess) lastError else null,
                )
            }
        }
    }

    private fun cancelLoadMoreJobs() {
        loadMoreJobs.values.forEach { it.cancel() }
        loadMoreJobs.clear()
    }

    fun reloadAllCatalogs() {
        _uiState.update { it.copy(addonWarningMessage = null) }
        apiClient.clearCaches()
        loadCatalogsForCurrentState(preserveExisting = true)
    }

    fun loadCatalogsForCurrentState(preserveExisting: Boolean = false) {
        catalogLoadJob?.cancel()
        cancelLoadMoreJobs()
        val isFanMadeMode = _uiState.value.activeFilter == HomeFilter.FAN_MADE ||
            _uiState.value.advancedFilters.fanMadeOnly
        if (isFanMadeMode) {
            loadFanMadeCatalogs()
            return
        }
        if (_uiState.value.activeFilter == HomeFilter.ANIMES) {
            loadAnimeCatalogs()
            return
        }
        val filterType = _uiState.value.activeFilter.typeKey
        val enabledAddons = _uiState.value.addons
            .filter { it.isEnabled }
            .sortedByDescending { isFeaturedBrAddon(it) }
        val lang = _uiState.value.language
        val previousByKey = if (preserveExisting) {
            _uiState.value.catalogSections
                .filter { it.items.isNotEmpty() }
                .associateBy { it.key }
        } else {
            emptyMap()
        }

        val catalogBuckets = enabledAddons
            .filter { addon -> addon.manifest.hasResource("catalog") || addon.manifest.catalogs.isNotEmpty() }
            .map { addon ->
                addon.manifest.catalogs
                    .filter { cat ->
                        !cat.requiresExtra() &&
                            (filterType == null || cat.type.equals(filterType, ignoreCase = true))
                    }
                    .map { cat -> addon to cat }
                    .distinctBy { (a, c) -> "${a.manifest.id}|${a.baseUrl}|${c.type}|${c.id}" }
            }
            .filter { it.isNotEmpty() }

        val descriptors = catalogBuckets.flatten()
            .distinctBy { (addon, cat) -> "${addon.manifest.id}|${addon.baseUrl}|${cat.type}|${cat.id}" }

        val initialSections = descriptors.map { (addon, cat) ->
            val key = "${addon.manifest.id}|${addon.baseUrl}|${cat.type}|${cat.id}"
            val cached = previousByKey[key]
            CatalogSection(
                key = key,
                addonName = addon.manifest.name,
                addonBaseUrl = addon.baseUrl,
                catalog = cat,
                displayTitle = StremioApiClient.formatCatalogTitle(cat.name, cat.type, lang),
                items = cached?.items.orEmpty(),
                isLoading = cached == null || cached.items.isEmpty(),
                isLoadingMore = false,
                nextSkip = cached?.nextSkip ?: 50,
                hasMore = cached?.hasMore ?: true,
                errorMessage = null,
            )
        }

        _uiState.update {
            it.copy(
                catalogSections = initialSections,
                featuredItem = if (initialSections.isEmpty()) null else it.featuredItem,
            )
        }

        if (initialSections.isEmpty()) return

        catalogLoadJob = viewModelScope.launch {
            initialSections.forEach { section ->
                launch {
                    val result = runCatching {
                        apiClient.fetchCatalog(
                            baseUrl = section.addonBaseUrl,
                            type = section.catalog.type,
                            catalogId = section.catalog.id,
                            skip = 0,
                            sourceAddonName = section.addonName,
                        )
                    }.getOrElse { Result.failure(it) }

                    _uiState.update { current ->
                        val hideAdult = current.advancedSettings.isParentalPinEnabled &&
                            current.advancedSettings.lockAdultContent &&
                            !current.isParentalUnlockedForSession
                        var warningMsg = current.addonWarningMessage
                        val updatedSections = current.catalogSections.map { existing ->
                            if (existing.key == section.key) {
                                result.fold(
                                    onSuccess = { items ->
                                        val deduped = items
                                            .distinctBy { "${it.type}:${it.id}" }
                                            .let { list -> if (hideAdult) list.filterNot(::isAdultContentMeta) else list }
                                        existing.copy(
                                            items = deduped,
                                            isLoading = false,
                                            isLoadingMore = false,
                                            nextSkip = items.size.coerceAtLeast(1),
                                            hasMore = deduped.isNotEmpty(),
                                            errorMessage = null,
                                        )
                                    },
                                    onFailure = { err ->
                                        // Never erase already-loaded items when a background refresh returns 401 or fails
                                        if (existing.items.isNotEmpty()) {
                                            existing.copy(
                                                isLoading = false,
                                                isLoadingMore = false,
                                                errorMessage = null,
                                            )
                                        } else {
                                            warningMsg = "Aviso: ${section.addonName} não respondeu a tempo."
                                            existing.copy(
                                                isLoading = false,
                                                hasMore = false,
                                                errorMessage = err.message ?: "Error loading catalog.",
                                            )
                                        }
                                    },
                                )
                            } else {
                                existing
                            }
                        }
                        val heroList = updatedSections
                            .flatMap { it.items }
                            .filter { !it.background.isNullOrBlank() || !it.poster.isNullOrBlank() }
                            .distinctBy { "${it.type}:${it.id}" }
                            .take(5)
                        val heroCandidate = heroList.firstOrNull()
                        current.copy(
                            catalogSections = updatedSections,
                            heroItems = heroList.ifEmpty { current.heroItems },
                            featuredItem = heroCandidate ?: current.featuredItem,
                            addonWarningMessage = warningMsg,
                        )
                    }
                }
            }
        }
    }

    private fun loadAnimeCatalogs() {
        val enabledAddons = _uiState.value.addons
            .filter { it.isEnabled }
            .sortedByDescending { isFeaturedBrAddon(it) }
        val lang = _uiState.value.language

        val nativeAnimeDescriptors = enabledAddons
            .filter { it.manifest.hasResource("catalog") || it.manifest.catalogs.isNotEmpty() }
            .flatMap { addon ->
                addon.manifest.catalogs
                    .filter { cat ->
                        !cat.requiresExtra() && (
                            cat.type.equals("anime", ignoreCase = true) ||
                                cat.name.contains("anime", ignoreCase = true) ||
                                cat.id.contains("anime", ignoreCase = true)
                            )
                    }
                    .map { cat -> addon to cat }
            }
            .distinctBy { (addon, cat) -> "anime_nat|${addon.manifest.id}|${addon.baseUrl}|${cat.type}|${cat.id}" }

        val cinemetaAddon = enabledAddons.firstOrNull {
            it.manifestUrl.equals(CINEMETA_MANIFEST_URL, ignoreCase = true)
        }
        val popularCatalogAddon = cinemetaAddon
            ?: enabledAddons.firstOrNull { a ->
                a.manifest.catalogs.any { it.type.equals("series", ignoreCase = true) && !it.requiresExtra() }
            }

        val nativeSections = nativeAnimeDescriptors.map { (addon, cat) ->
            CatalogSection(
                key = "anime_nat|${addon.manifest.id}|${addon.baseUrl}|${cat.type}|${cat.id}",
                addonName = addon.manifest.name,
                addonBaseUrl = addon.baseUrl,
                catalog = cat,
                displayTitle = StremioApiClient.formatCatalogTitle(cat.name, cat.type, lang),
                isLoading = true,
                nextSkip = 50,
                hasMore = true,
            )
        }

        val genreSections = buildList {
            if (popularCatalogAddon != null) {
                add(
                    CatalogSection(
                        key = "anime_genre|Animation|series|top",
                        addonName = popularCatalogAddon.manifest.name,
                        addonBaseUrl = popularCatalogAddon.baseUrl,
                        catalog = CatalogDescriptor(type = "series", id = "top", name = "Animes Populares"),
                        displayTitle = "Animes Populares",
                        isLoading = true,
                        nextSkip = 50,
                        hasMore = true,
                    )
                )
                add(
                    CatalogSection(
                        key = "anime_genre|2026|series|year",
                        addonName = popularCatalogAddon.manifest.name,
                        addonBaseUrl = popularCatalogAddon.baseUrl,
                        catalog = CatalogDescriptor(type = "series", id = "year", name = "Lançamentos da Temporada"),
                        displayTitle = "Lançamentos da Temporada",
                        isLoading = true,
                        nextSkip = 50,
                        hasMore = false,
                    )
                )
                add(
                    CatalogSection(
                        key = "anime_genre|Animation|movie|top",
                        addonName = popularCatalogAddon.manifest.name,
                        addonBaseUrl = popularCatalogAddon.baseUrl,
                        catalog = CatalogDescriptor(type = "movie", id = "top", name = "Filmes de Anime & Animação"),
                        displayTitle = "Filmes de Anime & Animação",
                        isLoading = true,
                        nextSkip = 50,
                        hasMore = true,
                    )
                )
            }
        }

        val searchTargets = enabledAddons
            .flatMap { addon ->
                addon.manifest.catalogs
                    .filter { cat -> cat.supportsSearch() && (cat.type.equals("anime", true) || cat.type.equals("series", true)) }
                    .distinctBy { it.type.lowercase() }
                    .map { cat -> addon to cat }
            }
        val dubbedSection = if (searchTargets.isNotEmpty()) {
            val (firstAddon, firstCat) = searchTargets.first()
            listOf(
                CatalogSection(
                    key = "anime_search|dublado",
                    addonName = firstAddon.manifest.name,
                    addonBaseUrl = firstAddon.baseUrl,
                    catalog = CatalogDescriptor(type = firstCat.type, id = "anime_dublado", name = "Dublados / Legendados"),
                    displayTitle = "Dublados / Legendados",
                    isLoading = true,
                    hasMore = false,
                )
            )
        } else {
            emptyList()
        }

        // Put native anime catalogs and curated Animation carousels together
        val allSections = (nativeSections + genreSections + dubbedSection)
        _uiState.update {
            it.copy(
                catalogSections = allSections,
                heroItems = emptyList(),
                featuredItem = null,
            )
        }
        if (allSections.isEmpty()) return

        fun applyAnimeResults(sectionKey: String, res: Result<List<MetaItem>>, hasMoreDefault: Boolean, filterAnimation: Boolean = false) {
            _uiState.update { current ->
                val hideAdult = current.advancedSettings.isParentalPinEnabled &&
                    current.advancedSettings.lockAdultContent &&
                    !current.isParentalUnlockedForSession
                val updatedSections = current.catalogSections.map { existing ->
                    if (existing.key == sectionKey) {
                        res.fold(
                            onSuccess = { rawItems ->
                                val filtered = if (filterAnimation) {
                                    rawItems.filter { item ->
                                        item.genres.any { g ->
                                            g.contains("animation", true) || g.contains("anime", true) || g.contains("animação", true)
                                        }
                                    }.ifEmpty { rawItems }
                                } else {
                                    rawItems
                                }
                                val deduped = filtered
                                    .distinctBy { "${it.type}:${it.id}" }
                                    .let { list -> if (hideAdult) list.filterNot(::isAdultContentMeta) else list }
                                existing.copy(
                                    items = deduped,
                                    isLoading = false,
                                    isLoadingMore = false,
                                    nextSkip = rawItems.size.coerceAtLeast(1),
                                    hasMore = hasMoreDefault && rawItems.isNotEmpty(),
                                    errorMessage = null,
                                )
                            },
                            onFailure = { err ->
                                existing.copy(
                                    isLoading = false,
                                    isLoadingMore = false,
                                    hasMore = false,
                                    errorMessage = err.message ?: "Erro ao carregar catálogo de animes.",
                                )
                            },
                        )
                    } else existing
                }
                val heroList = updatedSections
                    .flatMap { it.items }
                    .filter { !it.background.isNullOrBlank() || !it.poster.isNullOrBlank() }
                    .distinctBy { "${it.type}:${it.id}" }
                    .take(5)
                current.copy(
                    catalogSections = updatedSections,
                    heroItems = heroList.ifEmpty { current.heroItems },
                    featuredItem = heroList.firstOrNull() ?: current.featuredItem,
                )
            }
        }

        catalogLoadJob = viewModelScope.launch {
            nativeAnimeDescriptors.forEachIndexed { idx, (addon, cat) ->
                val sectionKey = nativeSections[idx].key
                launch {
                    val res = runCatching {
                        apiClient.fetchCatalog(
                            baseUrl = addon.baseUrl,
                            type = cat.type,
                            catalogId = cat.id,
                            skip = 0,
                            sourceAddonName = addon.manifest.name,
                        )
                    }.getOrElse { Result.failure(it) }
                    applyAnimeResults(sectionKey, res, hasMoreDefault = true)
                }
            }

            genreSections.forEach { sec ->
                val parts = sec.key.split("|")
                val genreValue = parts.getOrNull(1)
                val isYearFilter = sec.catalog.id == "year"
                launch {
                    val res = runCatching {
                        apiClient.fetchCatalog(
                            baseUrl = sec.addonBaseUrl,
                            type = sec.catalog.type,
                            catalogId = sec.catalog.id,
                            genre = genreValue,
                            skip = 0,
                            sourceAddonName = sec.addonName,
                        )
                    }.getOrElse { Result.failure(it) }
                    applyAnimeResults(sec.key, res, hasMoreDefault = sec.hasMore, filterAnimation = isYearFilter)
                }
            }

            if (dubbedSection.isNotEmpty()) {
                val secKey = dubbedSection.first().key
                launch {
                    val queries = listOf("anime", "dublado")
                    val outcomes = coroutineScope {
                        searchTargets.flatMap { (addon, cat) ->
                            queries.map { q ->
                                async {
                                    runCatching {
                                        apiClient.fetchCatalog(
                                            baseUrl = addon.baseUrl,
                                            type = cat.type,
                                            catalogId = cat.id,
                                            searchQuery = q,
                                            sourceAddonName = addon.manifest.name,
                                        )
                                    }.getOrElse { Result.failure(it) }
                                }
                            }
                        }.awaitAll()
                    }
                    val merged = linkedMapOf<String, MetaItem>()
                    var anyOk = false
                    var lastErr: Throwable? = null
                    outcomes.forEach { r ->
                        r.onSuccess { list ->
                            anyOk = true
                            list.forEach { item -> merged.putIfAbsent("${item.type}:${item.id}", item) }
                        }.onFailure { lastErr = it }
                    }
                    val combinedRes = if (anyOk || merged.isNotEmpty()) {
                        Result.success(merged.values.toList())
                    } else {
                        Result.failure(lastErr ?: Exception("Sem resultados de animes dublados."))
                    }
                    applyAnimeResults(secKey, combinedRes, hasMoreDefault = false)
                }
            }
        }
    }

    private fun loadFanMadeCatalogs() {
        val enabledAddons = _uiState.value.addons.filter { it.isEnabled }
        val typeFilterKey = _uiState.value.advancedFilters.typeFilter.typeKey
        val communityDescriptors = enabledAddons
            .filter { !it.isDefault && (it.manifest.hasResource("catalog") || it.manifest.catalogs.isNotEmpty()) }
            .flatMap { addon ->
                addon.manifest.catalogs
                    .filter { cat -> !cat.requiresExtra() && (typeFilterKey == null || cat.type.equals(typeFilterKey, true)) }
                    .map { cat -> addon to cat }
            }
            .distinctBy { (addon, cat) -> "fan_comm|${addon.manifest.id}|${addon.baseUrl}|${cat.type}|${cat.id}" }
            .take(6)

        val searchAddonTarget = enabledAddons
            .flatMap { addon ->
                addon.manifest.catalogs
                    .filter { cat -> cat.supportsSearch() && (typeFilterKey == null || cat.type.equals(typeFilterKey, true)) }
                    .distinctBy { it.type.lowercase() }
                    .map { cat -> addon to cat }
            }

        val fanQueries = listOf(
            "fan film" to "Fan Films",
            "fan edit" to "Fan Edits",
            "fan made" to "Fan Made",
            "web series" to "Web Series",
        )

        val communitySections = communityDescriptors.map { (addon, cat) ->
            CatalogSection(
                key = "fan_comm|${addon.manifest.id}|${addon.baseUrl}|${cat.type}|${cat.id}",
                addonName = addon.manifest.name,
                addonBaseUrl = addon.baseUrl,
                catalog = cat,
                displayTitle = "${addon.manifest.name} • ${cat.name}",
                isLoading = true,
                hasMore = false,
            )
        }

        val querySections = if (searchAddonTarget.isNotEmpty()) {
            fanQueries.map { (q, title) ->
                val (addon, cat) = searchAddonTarget.first()
                CatalogSection(
                    key = "fan_q|$q",
                    addonName = addon.manifest.name,
                    addonBaseUrl = addon.baseUrl,
                    catalog = CatalogDescriptor(type = cat.type, id = "fan_$q", name = title),
                    displayTitle = title,
                    isLoading = true,
                    hasMore = false,
                )
            }
        } else {
            emptyList()
        }

        val allSections = communitySections + querySections
        _uiState.update {
            it.copy(catalogSections = allSections, featuredItem = null)
        }
        if (allSections.isEmpty()) return

        catalogLoadJob = viewModelScope.launch {
            communityDescriptors.forEachIndexed { idx, (addon, cat) ->
                val sectionKey = communitySections[idx].key
                launch {
                    val res = apiClient.fetchCatalog(
                        baseUrl = addon.baseUrl,
                        type = cat.type,
                        catalogId = cat.id,
                        skip = 0,
                        sourceAddonName = addon.manifest.name,
                    )
                    _uiState.update { current ->
                        current.copy(
                            catalogSections = current.catalogSections.map { existing ->
                                if (existing.key == sectionKey) {
                                    res.fold(
                                        onSuccess = { items ->
                                            existing.copy(
                                                items = items.distinctBy { "${it.type}:${it.id}" },
                                                isLoading = false,
                                                hasMore = false,
                                                errorMessage = null,
                                            )
                                        },
                                        onFailure = { err ->
                                            existing.copy(
                                                isLoading = false,
                                                hasMore = false,
                                                errorMessage = err.message ?: "Error loading community catalog.",
                                            )
                                        },
                                    )
                                } else existing
                            }
                        )
                    }
                }
            }

            if (searchAddonTarget.isNotEmpty()) {
                fanQueries.forEach { (q, _) ->
                    val sectionKey = "fan_q|$q"
                    launch {
                        val outcomes = coroutineScope {
                            searchAddonTarget.map { (addon, cat) ->
                                async {
                                    apiClient.fetchCatalog(
                                        baseUrl = addon.baseUrl,
                                        type = cat.type,
                                        catalogId = cat.id,
                                        searchQuery = q,
                                        sourceAddonName = addon.manifest.name,
                                    )
                                }
                            }.awaitAll()
                        }
                        val merged = linkedMapOf<String, MetaItem>()
                        outcomes.forEach { res ->
                            res.onSuccess { list ->
                                list.forEach { item ->
                                    merged.putIfAbsent("${item.type}:${item.id}", item)
                                }
                            }
                        }
                        _uiState.update { current ->
                            current.copy(
                                catalogSections = current.catalogSections.map { existing ->
                                    if (existing.key == sectionKey) {
                                        existing.copy(
                                            items = merged.values.toList(),
                                            isLoading = false,
                                            hasMore = false,
                                            errorMessage = null,
                                        )
                                    } else existing
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    fun loadMoreCatalogSection(sectionKey: String) {
        if (sectionKey.startsWith("fan_") || sectionKey.startsWith("anime_search|")) return
        if (loadMoreJobs[sectionKey]?.isActive == true) return
        val section = _uiState.value.catalogSections.firstOrNull { it.key == sectionKey } ?: return
        if (section.isLoading || section.isLoadingMore || !section.hasMore) return

        val skipToFetch = section.nextSkip
        val genreParam = if (sectionKey.startsWith("anime_genre|")) {
            sectionKey.split("|").getOrNull(1)
        } else {
            null
        }
        _uiState.update { current ->
            current.copy(
                catalogSections = current.catalogSections.map {
                    if (it.key == sectionKey) it.copy(isLoadingMore = true) else it
                }
            )
        }

        val job = viewModelScope.launch {
            try {
                val result = apiClient.fetchCatalog(
                    baseUrl = section.addonBaseUrl,
                    type = section.catalog.type,
                    catalogId = section.catalog.id,
                    genre = genreParam,
                    skip = skipToFetch,
                    sourceAddonName = section.addonName,
                )
                _uiState.update { current ->
                    current.copy(
                        catalogSections = current.catalogSections.map { existing ->
                            if (existing.key == sectionKey) {
                                result.fold(
                                    onSuccess = { newItems ->
                                        val existingKeys = existing.items.map { "${it.type}:${it.id}" }.toSet()
                                        val uniqueNew = newItems.filter { "${it.type}:${it.id}" !in existingKeys }
                                        existing.copy(
                                            items = existing.items + uniqueNew,
                                            isLoadingMore = false,
                                            nextSkip = skipToFetch + newItems.size.coerceAtLeast(1),
                                            hasMore = uniqueNew.isNotEmpty(),
                                        )
                                    },
                                    onFailure = {
                                        existing.copy(isLoadingMore = false)
                                    },
                                )
                            } else existing
                        }
                    )
                }
            } finally {
                loadMoreJobs.remove(sectionKey)
            }
        }
        loadMoreJobs[sectionKey] = job
    }

    fun retryCatalogSection(sectionKey: String) {
        if (sectionKey.startsWith("anime_")) {
            loadAnimeCatalogs()
            return
        }
        val section = _uiState.value.catalogSections.firstOrNull { it.key == sectionKey } ?: return
        val isFanQuery = sectionKey.startsWith("fan_q|")
        val isFanComm = sectionKey.startsWith("fan_comm|")

        _uiState.update { current ->
            current.copy(
                catalogSections = current.catalogSections.map {
                    if (it.key == sectionKey) {
                        it.copy(
                            isLoading = true,
                            isLoadingMore = false,
                            errorMessage = null,
                            hasMore = !isFanQuery && !isFanComm,
                        )
                    } else it
                }
            )
        }

        if (isFanQuery) {
            val query = sectionKey.removePrefix("fan_q|")
            val typeFilterKey = _uiState.value.advancedFilters.typeFilter.typeKey
            val searchTargets = _uiState.value.addons
                .filter { it.isEnabled }
                .flatMap { addon ->
                    addon.manifest.catalogs
                        .filter { cat ->
                            cat.supportsSearch() && (typeFilterKey == null || cat.type.equals(typeFilterKey, true))
                        }
                        .distinctBy { it.type.lowercase() }
                        .map { cat -> addon to cat }
                }
            viewModelScope.launch {
                val outcomes = coroutineScope {
                    searchTargets.map { (addon, cat) ->
                        async {
                            apiClient.fetchCatalog(
                                baseUrl = addon.baseUrl,
                                type = cat.type,
                                catalogId = cat.id,
                                searchQuery = query,
                                sourceAddonName = addon.manifest.name,
                                bypassCache = true,
                            )
                        }
                    }.awaitAll()
                }
                val merged = linkedMapOf<String, MetaItem>()
                var anySuccess = false
                var lastError: String? = null
                outcomes.forEach { res ->
                    res.onSuccess { list ->
                        anySuccess = true
                        list.forEach { item ->
                            merged.putIfAbsent("${item.type}:${item.id}", item)
                        }
                    }.onFailure { err ->
                        lastError = err.message
                    }
                }
                _uiState.update { current ->
                    current.copy(
                        catalogSections = current.catalogSections.map { existing ->
                            if (existing.key == sectionKey) {
                                existing.copy(
                                    items = merged.values.toList(),
                                    isLoading = false,
                                    hasMore = false,
                                    errorMessage = if (!anySuccess) lastError else null,
                                )
                            } else existing
                        }
                    )
                }
            }
            return
        }

        viewModelScope.launch {
            val result = apiClient.fetchCatalog(
                baseUrl = section.addonBaseUrl,
                type = section.catalog.type,
                catalogId = section.catalog.id,
                skip = 0,
                sourceAddonName = section.addonName,
                bypassCache = true,
            )
            _uiState.update { current ->
                current.copy(
                    catalogSections = current.catalogSections.map { existing ->
                        if (existing.key == sectionKey) {
                            result.fold(
                                onSuccess = { items ->
                                    val deduped = items.distinctBy { m -> "${m.type}:${m.id}" }
                                    existing.copy(
                                        items = deduped,
                                        isLoading = false,
                                        isLoadingMore = false,
                                        nextSkip = 100,
                                        hasMore = !isFanComm && deduped.isNotEmpty(),
                                        errorMessage = null,
                                    )
                                },
                                onFailure = { err ->
                                    existing.copy(isLoading = false, hasMore = false, errorMessage = err.message)
                                },
                            )
                        } else existing
                    }
                )
            }
        }
    }

    // Addon Manager actions (with optional Parental PIN gate)
    fun openAddonManager() {
        val state = _uiState.value
        if (state.advancedSettings.isParentalPinEnabled &&
            state.advancedSettings.lockAddonManager &&
            !state.isParentalUnlockedForSession
        ) {
            _uiState.update { it.copy(pendingPinForAddons = true, parentalPinError = null) }
            return
        }
        _uiState.update {
            it.copy(isAddonManagerOpen = true, addonInstallState = AddonInstallState.Idle)
        }
    }

    fun dismissParentalPinPrompt() {
        _uiState.update { it.copy(pendingPinForAddons = false, parentalPinError = null) }
    }

    fun verifyParentalPin(enteredPin: String) {
        val expected = _uiState.value.advancedSettings.parentalPin
        if (expected != null && enteredPin == expected) {
            val openAddons = _uiState.value.pendingPinForAddons
            _uiState.update {
                it.copy(
                    isParentalUnlockedForSession = true,
                    pendingPinForAddons = false,
                    parentalPinError = null,
                    isAddonManagerOpen = if (openAddons) true else it.isAddonManagerOpen,
                )
            }
            loadCatalogsForCurrentState()
        } else {
            _uiState.update { it.copy(parentalPinError = "PIN incorreto. Tente novamente.") }
        }
    }

    fun dismissAddonWarning() {
        _uiState.update { it.copy(addonWarningMessage = null) }
    }

    fun closeAddonManager() {
        _uiState.update {
            it.copy(isAddonManagerOpen = false, addonInstallState = AddonInstallState.Idle)
        }
    }

    fun clearAddonInstallFeedback() {
        _uiState.update { it.copy(addonInstallState = AddonInstallState.Idle) }
    }

    fun installAddon(rawUrl: String) {
        if (rawUrl.isBlank()) {
            _uiState.update {
                it.copy(addonInstallState = AddonInstallState.Error("Cole a URL de um manifest.json válido."))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(addonInstallState = AddonInstallState.Installing) }
            val result = apiClient.fetchManifest(rawUrl)
            result.fold(
                onSuccess = { (normalizedUrl, manifest) ->
                    val baseUrl = apiClient.extractBaseUrl(normalizedUrl)
                    val isDefault = normalizedUrl.equals(CINEMETA_MANIFEST_URL, ignoreCase = true) ||
                        normalizedUrl.equals(OPENSUBTITLES_MANIFEST_URL, ignoreCase = true)
                    val newAddon = InstalledAddon(
                        manifestUrl = normalizedUrl,
                        baseUrl = baseUrl,
                        manifest = manifest,
                        isEnabled = true,
                        isDefault = isDefault,
                    )
                    var updatedSnapshot: List<InstalledAddon> = emptyList()
                    _uiState.update { state ->
                        val current = state.addons.toMutableList()
                        val existingIdx = current.indexOfFirst {
                            it.manifestUrl.equals(normalizedUrl, ignoreCase = true)
                        }
                        if (existingIdx >= 0) {
                            current[existingIdx] = newAddon
                        } else {
                            current.add(newAddon)
                        }
                        updatedSnapshot = current
                        state.copy(
                            addons = current,
                            addonInstallState = AddonInstallState.Success(manifest.name),
                        )
                    }
                    storageRepository.saveAddons(updatedSnapshot)
                    scheduleCloudAppDataSync()
                    loadCatalogsForCurrentState()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            addonInstallState = AddonInstallState.Error(
                                error.message ?: "Não foi possível instalar o addon."
                            )
                        )
                    }
                },
            )
        }
    }

    fun replaceAddonManifestUrl(oldUrl: String, newRawUrl: String) {
        val trimmed = newRawUrl.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(addonInstallState = AddonInstallState.Error("Cole a URL atualizada do manifest.json."))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(addonInstallState = AddonInstallState.Installing) }
            val existing = _uiState.value.addons.firstOrNull {
                it.manifestUrl.equals(oldUrl, ignoreCase = true)
            }
            val result = apiClient.fetchManifest(trimmed)
            val normFallback = trimmed.let {
                if (it.endsWith("/manifest.json", ignoreCase = true)) it else "${it.trimEnd('/')}/manifest.json"
            }
            result.fold(
                onSuccess = { (normalizedUrl, freshManifest) ->
                    val updatedAddon = InstalledAddon(
                        manifestUrl = normalizedUrl,
                        baseUrl = apiClient.extractBaseUrl(normalizedUrl),
                        manifest = freshManifest,
                        isEnabled = existing?.isEnabled ?: true,
                        isDefault = existing?.isDefault ?: false,
                    )
                    var snapshot: List<InstalledAddon> = emptyList()
                    _uiState.update { state ->
                        val next = state.addons.map { addon ->
                            if (addon.manifestUrl.equals(oldUrl, ignoreCase = true)) updatedAddon else addon
                        }
                        snapshot = next
                        state.copy(
                            addons = next,
                            addonInstallState = AddonInstallState.Success(freshManifest.name),
                        )
                    }
                    storageRepository.saveAddons(snapshot)
                    scheduleCloudAppDataSync()
                    loadCatalogsForCurrentState()
                },
                onFailure = { err ->
                    // Still allow updating the saved endpoint URL for Fênix Flix / King Cine even if offline
                    if (existing != null && isFeaturedBrAddon(existing)) {
                        val updatedAddon = existing.copy(
                            manifestUrl = normFallback,
                            baseUrl = apiClient.extractBaseUrl(normFallback),
                        )
                        var snapshot: List<InstalledAddon> = emptyList()
                        _uiState.update { state ->
                            val next = state.addons.map { addon ->
                                if (addon.manifestUrl.equals(oldUrl, ignoreCase = true)) updatedAddon else addon
                            }
                            snapshot = next
                            val nextTests = state.addonConnectionTests.toMutableMap().apply {
                                remove(oldUrl.lowercase())
                                remove(normFallback.lowercase())
                            }
                            state.copy(
                                addons = next,
                                addonConnectionTests = nextTests,
                                addonInstallState = AddonInstallState.Success(
                                    "${existing.manifest.name} (URL salva)"
                                ),
                            )
                        }
                        storageRepository.saveAddons(snapshot)
                        scheduleCloudAppDataSync()
                    } else {
                        _uiState.update {
                            it.copy(
                                addonInstallState = AddonInstallState.Error(
                                    err.message ?: "Não foi possível validar o novo manifesto."
                                )
                            )
                        }
                    }
                },
            )
        }
    }

    fun testAddonConnection(rawManifestUrl: String) {
        val key = rawManifestUrl.trim().lowercase()
        if (key.isEmpty()) return
        val basePreview = runCatching { apiClient.extractBaseUrl(apiClient.normalizeManifestUrl(rawManifestUrl)) }
            .getOrElse { rawManifestUrl.trim() }
        _uiState.update { state ->
            state.copy(
                addonConnectionTests = state.addonConnectionTests + (
                    key to AddonConnectionTestState(
                        isTesting = true,
                        baseUrl = basePreview,
                    )
                    )
            )
        }
        viewModelScope.launch {
            val result = apiClient.testAddonConnection(rawManifestUrl)
            _uiState.update { state ->
                state.copy(
                    addonConnectionTests = state.addonConnectionTests + (key to result)
                )
            }
        }
    }

    fun restoreDefaultCinemeta() {
        installAddon(CINEMETA_MANIFEST_URL)
    }

    fun toggleAddonEnabled(manifestUrl: String, enabled: Boolean) {
        var updatedSnapshot: List<InstalledAddon> = emptyList()
        _uiState.update { state ->
            val updated = state.addons.map { addon ->
                if (addon.manifestUrl.equals(manifestUrl, ignoreCase = true)) {
                    addon.copy(isEnabled = enabled)
                } else addon
            }
            updatedSnapshot = updated
            state.copy(addons = updated)
        }
        viewModelScope.launch {
            storageRepository.saveAddons(updatedSnapshot)
            scheduleCloudAppDataSync()
        }
        loadCatalogsForCurrentState()
    }

    fun removeAddon(manifestUrl: String) {
        var updatedSnapshot: List<InstalledAddon> = emptyList()
        _uiState.update { state ->
            val updated = state.addons.filterNot {
                it.manifestUrl.equals(manifestUrl, ignoreCase = true)
            }
            updatedSnapshot = updated
            state.copy(addons = updated)
        }
        viewModelScope.launch {
            storageRepository.saveAddons(updatedSnapshot)
            scheduleCloudAppDataSync()
        }
        loadCatalogsForCurrentState()
    }

    // Details, ALL Seasons/Episodes, Streams & Subtitles
    fun openMediaDetail(preview: MetaItem) {
        detailJob?.cancel()
        streamsJob?.cancel()
        subtitlesJob?.cancel()
        _uiState.update {
            it.copy(
                detailState = DetailUiState.Loading(preview),
                isShowingSourcesScreen = false,
                selectedSeason = 1,
                selectedEpisodeId = null,
                selectedSubtitle = null,
                streamsState = if (preview.isEpisodic || isLiteModeActive) StreamsUiState.Idle else StreamsUiState.Loading,
                subtitlesState = if (preview.isEpisodic || isLiteModeActive) SubtitlesUiState.Idle else SubtitlesUiState.Loading,
            )
        }

        detailJob = viewModelScope.launch {
            val enabledAddons = _uiState.value.addons.filter { it.isEnabled }
            val configuredMetaTargets = enabledAddons
                .filter { it.manifest.supportsResource("meta", preview.type, preview.id) }
                .map { it.baseUrl to it.manifest.name }
                .ifEmpty { enabledAddons.filter { it.manifest.hasResource("meta") }.map { it.baseUrl to it.manifest.name } }
                .toMutableList()

            // Always ensure Cinemeta is queried for full seasons & episodes of IMDb series/movies
            val cinemetaBase = "https://v3-cinemeta.strem.io"
            if (preview.id.startsWith("tt") &&
                configuredMetaTargets.none { it.first.equals(cinemetaBase, ignoreCase = true) }
            ) {
                configuredMetaTargets.add(0, cinemetaBase to "Cinemeta")
            }

            val metaResults = coroutineScope {
                configuredMetaTargets.map { (baseUrl, addonName) ->
                    async {
                        runCatching {
                            withTimeoutOrNull(18_000L) {
                                apiClient.fetchMeta(
                                    baseUrl = baseUrl,
                                    type = preview.type,
                                    id = preview.id,
                                    sourceAddonName = addonName,
                                )
                            } ?: Result.failure(SocketTimeoutException("Tempo esgotado em $addonName"))
                        }.getOrElse { Result.failure(it) }
                    }
                }.awaitAll()
            }

            val successfulMetas = metaResults.mapNotNull { it.getOrNull() }
            val lastError = metaResults.firstNotNullOfOrNull { it.exceptionOrNull()?.message }

            // Pick the richest metadata (especially the one with the MOST episodes/videos!)
            val finalMeta = successfulMetas.maxByOrNull { meta ->
                meta.videos.size * 10 + (if (!meta.description.isNullOrBlank()) 2 else 0) +
                    (if (!meta.background.isNullOrBlank()) 1 else 0)
            }

            if (finalMeta != null) {
                val sortedSeasons = finalMeta.videos.map { it.season }.distinct().sorted()
                val defaultSeason = sortedSeasons.firstOrNull { it >= 1 } ?: sortedSeasons.firstOrNull() ?: 1

                _uiState.update {
                    it.copy(
                        detailState = DetailUiState.Success(finalMeta),
                        selectedSeason = defaultSeason,
                    )
                }
                // For movies, silently preload streams/subtitles unless Ultra-Lite TV Box mode is active.
                // In Lite mode or for series, streams are ONLY loaded after clicking Watch/Sources or an episode.
                if (!finalMeta.isEpisodic && !isLiteModeActive) {
                    fetchStreamsFor(finalMeta.type, finalMeta.id)
                    fetchSubtitlesFor(finalMeta.type, finalMeta.id)
                }
            } else {
                _uiState.update {
                    it.copy(
                        detailState = DetailUiState.Error(
                            preview = preview,
                            message = lastError ?: "Failed to load complete details.",
                        )
                    )
                }
                if (!preview.isEpisodic && !isLiteModeActive) {
                    fetchStreamsFor(preview.type, preview.id)
                    fetchSubtitlesFor(preview.type, preview.id)
                }
            }
        }
    }

    private fun resolveEpisodeStreamId(meta: MetaItem, ep: VideoEpisode): String {
        return if (meta.id.startsWith("tt")) {
            "${meta.id}:${ep.season}:${ep.episode}"
        } else {
            ep.id
        }
    }

    fun closeMediaDetail() {
        detailJob?.cancel()
        streamsJob?.cancel()
        subtitlesJob?.cancel()
        _uiState.update {
            it.copy(
                detailState = DetailUiState.Idle,
                isShowingSourcesScreen = false,
                streamsState = StreamsUiState.Idle,
                subtitlesState = SubtitlesUiState.Idle,
                selectedSubtitle = null,
                selectedEpisodeId = null,
            )
        }
    }

    fun openSourcesForMovie() {
        val meta = when (val st = _uiState.value.detailState) {
            is DetailUiState.Success -> st.meta
            is DetailUiState.Loading -> st.preview
            is DetailUiState.Error -> st.preview
            DetailUiState.Idle -> return
        }
        _uiState.update { it.copy(isShowingSourcesScreen = true) }
        if (_uiState.value.streamsState is StreamsUiState.Idle || _uiState.value.streamsState is StreamsUiState.Error) {
            fetchStreamsFor(meta.type, meta.id)
            fetchSubtitlesFor(meta.type, meta.id)
        }
    }

    fun backFromSources() {
        _uiState.update { it.copy(isShowingSourcesScreen = false) }
    }

    fun selectSeason(season: Int) {
        _uiState.update { it.copy(selectedSeason = season) }
    }

    fun selectEpisode(meta: MetaItem, episode: VideoEpisode) {
        val exactId = resolveEpisodeStreamId(meta, episode)
        val sameEpisode = _uiState.value.selectedEpisodeId == exactId
        _uiState.update {
            it.copy(
                selectedSeason = episode.season,
                selectedEpisodeId = exactId,
                isShowingSourcesScreen = true,
                selectedSubtitle = if (sameEpisode) it.selectedSubtitle else null,
            )
        }
        if (!sameEpisode || _uiState.value.streamsState is StreamsUiState.Idle || _uiState.value.streamsState is StreamsUiState.Error) {
            fetchStreamsFor(meta.type, exactId)
            fetchSubtitlesFor(meta.type, exactId)
        }
    }

    fun findNextEpisode(): VideoEpisode? {
        val meta = (_uiState.value.detailState as? DetailUiState.Success)?.meta ?: return null
        if (!meta.isEpisodic || meta.videos.isEmpty()) return null
        val selectedId = _uiState.value.selectedEpisodeId ?: return null
        val ordered = meta.videos.sortedWith(compareBy<VideoEpisode>({ it.season }, { it.episode }))
        val currentIdx = ordered.indexOfFirst { ep ->
            ep.id == selectedId || resolveEpisodeStreamId(meta, ep) == selectedId
        }
        if (currentIdx == -1 || currentIdx >= ordered.lastIndex) return null
        return ordered[currentIdx + 1]
    }

    fun goToNextEpisode() {
        val currentState = _uiState.value
        val meta = (currentState.detailState as? DetailUiState.Success)?.meta
            ?: currentState.activePlayerMeta
            ?: return
        val selectedId = currentState.selectedEpisodeId
            ?: currentState.activePlayerEpisode?.let { resolveEpisodeStreamId(meta, it) }
            ?: return
        val ordered = meta.videos.sortedWith(compareBy<VideoEpisode>({ it.season }, { it.episode }))
        val currentIdx = ordered.indexOfFirst { ep ->
            ep.id == selectedId || resolveEpisodeStreamId(meta, ep) == selectedId
        }
        val nextEp = if (currentIdx != -1 && currentIdx < ordered.lastIndex) ordered[currentIdx + 1] else return
        val autoPlay = currentState.advancedSettings.autoPlayNextEpisode
        val nextExactId = resolveEpisodeStreamId(meta, nextEp)

        if (!autoPlay) {
            closePlayer()
            selectEpisode(meta, nextEp)
            return
        }

        val currentAddonPref = currentState.activePlayerStream?.addonName
        _uiState.update {
            it.copy(
                selectedSeason = nextEp.season,
                selectedEpisodeId = nextExactId,
                activePlayerEpisode = nextEp,
                activePlayerTitle = "${meta.name} • T${nextEp.season}:E${nextEp.episode} - ${nextEp.title}",
                activePlayerInitialSeekMs = 0L,
            )
        }

        streamsJob?.cancel()
        subtitlesJob?.cancel()
        streamsJob = viewModelScope.launch {
            fetchSubtitlesFor(meta.type, nextExactId)
            val streamAddons = _uiState.value.addons
                .filter { it.isEnabled && it.manifest.hasResource("stream") }
                .sortedByDescending { isFeaturedBrAddon(it) }
            val responses = coroutineScope {
                streamAddons.map { addon ->
                    async {
                        runCatching {
                            withTimeoutOrNull(22_000L) {
                                val primary = apiClient.fetchStreams(addon.baseUrl, meta.type, nextExactId, addon.manifest.name)
                                if (meta.isAnime && primary.getOrNull().isNullOrEmpty() && nextExactId.startsWith("tt")) {
                                    apiClient.fetchStreams(addon.baseUrl, "series", nextExactId, addon.manifest.name)
                                } else {
                                    primary
                                }
                            } ?: Result.failure(SocketTimeoutException("Tempo esgotado em ${addon.manifest.name}"))
                        }.getOrElse { Result.failure(it) }
                    }
                }.awaitAll()
            }
            val streams = responses.flatMap { it.getOrNull().orEmpty() }
                .distinctBy { "${it.addonName}|${it.url.orEmpty()}|${it.externalUrl.orEmpty()}|${it.infoHash.orEmpty()}" }
                .sortedByDescending { it.isDirectPlayable }

            _uiState.update {
                it.copy(streamsState = StreamsUiState.Success(streams, queriedAddonCount = streamAddons.size))
            }

            val bestPlayable = streams.firstOrNull {
                (it.isDirectPlayable || it.isP2pPlayable) &&
                    (currentAddonPref == null || it.addonName.equals(currentAddonPref, true))
            } ?: streams.firstOrNull { it.isDirectPlayable || it.isP2pPlayable }

            if (bestPlayable != null) {
                playStream(bestPlayable, "${meta.name} • T${nextEp.season}:E${nextEp.episode} - ${nextEp.title}")
            } else {
                closePlayer()
                _uiState.update { it.copy(isShowingSourcesScreen = true) }
            }
        }
    }

    fun selectSubtitle(track: SubtitleTrack?) {
        _uiState.update { it.copy(selectedSubtitle = track) }
    }

    fun switchStreamInPlayer(stream: ResolvedStream, currentPositionMs: Long) {
        if (stream.isP2pPlayable) {
            p2pEngine.startStream(stream, _uiState.value.activePlayerTitle)
        } else {
            p2pEngine.stopAndClear()
        }
        val playableStream = if (!stream.isDirectPlayable && !stream.isP2pPlayable && !stream.externalUrl.isNullOrBlank()) {
            stream.copy(url = stream.externalUrl, isDirectPlayable = true)
        } else {
            stream
        }
        _uiState.update {
            it.copy(
                activePlayerStream = playableStream,
                activePlayerInitialSeekMs = currentPositionMs.coerceAtLeast(0L),
            )
        }
    }

    fun switchSubtitleInPlayer(track: SubtitleTrack?, currentPositionMs: Long) {
        _uiState.update {
            it.copy(
                selectedSubtitle = track,
                activePlayerSubtitle = track,
                activePlayerInitialSeekMs = currentPositionMs.coerceAtLeast(0L),
            )
        }
    }

    fun stepSubtitleSizeFromPlayer(delta: Int) {
        val current = _uiState.value.advancedSettings
        val next = current.copy(subtitleSize = current.subtitleSize.stepped(delta))
        updateAdvancedSettings(next)
    }

    fun pickSurpriseTitle() {
        val state = _uiState.value
        val hideAdult = state.advancedSettings.isParentalPinEnabled &&
            state.advancedSettings.lockAdultContent &&
            !state.isParentalUnlockedForSession
        val pool = state.catalogSections
            .flatMap { it.items }
            .distinctBy { "${it.type}:${it.id}" }
            .let { list -> if (hideAdult) list.filterNot(::isAdultContentMeta) else list }
        if (pool.isEmpty()) return
        val topPool = pool.sortedByDescending { it.imdbRating?.toDoubleOrNull() ?: 0.0 }
            .take(30)
        val picked = topPool.random()
        openMediaDetail(picked)
    }

    fun retryStreams() {
        val currentMeta = when (val st = _uiState.value.detailState) {
            is DetailUiState.Success -> st.meta
            is DetailUiState.Loading -> st.preview
            is DetailUiState.Error -> st.preview
            DetailUiState.Idle -> return
        }
        val targetId = if (currentMeta.isEpisodic) {
            _uiState.value.selectedEpisodeId ?: return
        } else {
            currentMeta.id
        }
        fetchStreamsFor(currentMeta.type, targetId)
        fetchSubtitlesFor(currentMeta.type, targetId)
    }

    private fun fetchStreamsFor(type: String, targetId: String) {
        streamsJob?.cancel()
        val streamAddons = _uiState.value.addons
            .filter { it.isEnabled && it.manifest.hasResource("stream") }
            .sortedByDescending { isFeaturedBrAddon(it) }
        if (streamAddons.isEmpty()) {
            _uiState.update {
                it.copy(streamsState = StreamsUiState.Success(emptyList(), queriedAddonCount = 0))
            }
            return
        }

        _uiState.update { it.copy(streamsState = StreamsUiState.Loading) }
        streamsJob = viewModelScope.launch {
            val responses = coroutineScope {
                streamAddons.map { addon ->
                    async {
                        runCatching {
                            withTimeoutOrNull(22_000L) {
                                val primary = apiClient.fetchStreams(
                                    baseUrl = addon.baseUrl,
                                    type = type,
                                    id = targetId,
                                    addonName = addon.manifest.name,
                                )
                                // For anime titles with IMDb IDs, also fallback to "series" route if addon only indexes anime under series
                                if (type.equals("anime", ignoreCase = true) &&
                                    primary.getOrNull().isNullOrEmpty() &&
                                    targetId.startsWith("tt")
                                ) {
                                    apiClient.fetchStreams(
                                        baseUrl = addon.baseUrl,
                                        type = "series",
                                        id = targetId,
                                        addonName = addon.manifest.name,
                                    )
                                } else {
                                    primary
                                }
                            } ?: Result.failure(SocketTimeoutException("Tempo esgotado em ${addon.manifest.name}"))
                        }.getOrElse { Result.failure(it) }
                    }
                }.awaitAll()
            }

            val allStreams = mutableListOf<ResolvedStream>()
            var anySuccess = false
            var lastError: String? = null
            for (res in responses) {
                res.onSuccess { list ->
                    anySuccess = true
                    allStreams.addAll(list)
                }.onFailure { err ->
                    lastError = err.message
                }
            }

            val dedupedStreams = allStreams.distinctBy { s ->
                "${s.addonName}|${s.url.orEmpty()}|${s.externalUrl.orEmpty()}|${s.infoHash.orEmpty()}"
            }

            _uiState.update {
                it.copy(
                    streamsState = if (dedupedStreams.isNotEmpty() || anySuccess) {
                        StreamsUiState.Success(
                            streams = dedupedStreams.sortedByDescending { s -> s.isDirectPlayable },
                            queriedAddonCount = streamAddons.size,
                        )
                    } else {
                        StreamsUiState.Error(
                            lastError ?: "Error querying stream addons."
                        )
                    }
                )
            }
        }
    }

    private fun fetchSubtitlesFor(type: String, targetId: String) {
        subtitlesJob?.cancel()
        val subAddons = _uiState.value.addons.filter {
            it.isEnabled && it.manifest.supportsResource("subtitles", type, targetId)
        }
        if (subAddons.isEmpty()) {
            _uiState.update {
                it.copy(
                    subtitlesState = SubtitlesUiState.Success(emptyList(), queriedAddonCount = 0),
                    selectedSubtitle = null,
                )
            }
            return
        }

        _uiState.update { it.copy(subtitlesState = SubtitlesUiState.Loading) }
        subtitlesJob = viewModelScope.launch {
            val responses = coroutineScope {
                subAddons.map { addon ->
                    async {
                        runCatching {
                            apiClient.fetchSubtitles(
                                baseUrl = addon.baseUrl,
                                type = type,
                                id = targetId,
                                addonName = addon.manifest.name,
                            )
                        }.getOrElse { Result.failure(it) }
                    }
                }.awaitAll()
            }

            val allSubs = mutableListOf<SubtitleTrack>()
            var anySuccess = false
            var lastError: String? = null
            for (res in responses) {
                res.onSuccess { list ->
                    anySuccess = true
                    allSubs.addAll(list)
                }.onFailure { err ->
                    lastError = err.message
                }
            }

            val sortedSubs = allSubs
                .sortedWith(compareByDescending<SubtitleTrack> { it.isPortuguese }.thenBy { it.displayLang })
                .take(40)
            val defaultSub = sortedSubs.firstOrNull { it.isPortuguese }

            _uiState.update {
                it.copy(
                    subtitlesState = if (sortedSubs.isNotEmpty() || anySuccess) {
                        SubtitlesUiState.Success(sortedSubs, queriedAddonCount = subAddons.size)
                    } else {
                        SubtitlesUiState.Error(lastError ?: "Error loading subtitles.")
                    },
                    selectedSubtitle = defaultSub,
                )
            }
        }
    }

    fun playStream(stream: ResolvedStream, mediaTitle: String) {
        val currentState = _uiState.value
        val currentMeta = when (val st = currentState.detailState) {
            is DetailUiState.Success -> st.meta
            is DetailUiState.Loading -> st.preview
            is DetailUiState.Error -> st.preview
            DetailUiState.Idle -> null
        }
        val currentEp = currentMeta?.videos?.firstOrNull { ep ->
            ep.id == currentState.selectedEpisodeId ||
                "${currentMeta.id}:${ep.season}:${ep.episode}" == currentState.selectedEpisodeId
        }
        val resumeKey = currentMeta?.let {
            ContinueWatchingEntry.buildKey(it.type, it.id, currentEp?.season, currentEp?.episode)
        }
        val savedSeek = resumeKey?.let { key ->
            currentState.activeContinueWatching.firstOrNull { it.key == key }?.positionMs ?: 0L
        } ?: 0L

        val resolvedForPlayer = if (!stream.isDirectPlayable && !stream.isP2pPlayable && !stream.externalUrl.isNullOrBlank()) {
            stream.copy(url = stream.externalUrl, isDirectPlayable = true)
        } else {
            stream
        }
        if (resolvedForPlayer.isP2pPlayable) {
            p2pEngine.startStream(resolvedForPlayer, mediaTitle)
        } else {
            p2pEngine.stopAndClear()
        }
        _uiState.update {
            it.copy(
                activePlayerStream = resolvedForPlayer,
                activePlayerSubtitle = it.selectedSubtitle,
                activePlayerTitle = mediaTitle,
                activePlayerMeta = currentMeta,
                activePlayerEpisode = currentEp,
                activePlayerInitialSeekMs = savedSeek,
                isPlayerMinimized = false,
            )
        }
    }

    fun resumeFromContinueWatching(entry: ContinueWatchingEntry) {
        val stream = entry.toResolvedStream()
        if (stream != null) {
            if (stream.isP2pPlayable) {
                p2pEngine.startStream(stream, entry.title)
            } else {
                p2pEngine.stopAndClear()
            }
            val meta = entry.toMetaItem()
            val ep = if (entry.season != null && entry.episode != null) {
                VideoEpisode(
                    id = entry.episodeId ?: "${entry.mediaId}:${entry.season}:${entry.episode}",
                    title = entry.episodeTitle ?: entry.title,
                    season = entry.season,
                    episode = entry.episode,
                )
            } else null
            _uiState.update {
                it.copy(
                    activePlayerStream = stream,
                    activePlayerSubtitle = null,
                    activePlayerTitle = if (ep != null) {
                        "${entry.title} • T${ep.season}:E${ep.episode}"
                    } else {
                        entry.title
                    },
                    activePlayerMeta = meta,
                    activePlayerEpisode = ep,
                    activePlayerInitialSeekMs = entry.positionMs,
                    isPlayerMinimized = false,
                )
            }
        } else {
            openMediaDetail(entry.toMetaItem())
        }
    }

    fun recordPlaybackProgress(positionMs: Long, durationMs: Long) {
        if (positionMs < 5_000L) return
        val state = _uiState.value
        val stream = state.activePlayerStream ?: return
        val meta = state.activePlayerMeta ?: return
        val ep = state.activePlayerEpisode
        val key = ContinueWatchingEntry.buildKey(meta.type, meta.id, ep?.season, ep?.episode)

        val finished = durationMs > 0L && (positionMs.toFloat() / durationMs.toFloat()) >= 0.95f
        if (!finished && key == lastPlaybackSyncKey && kotlin.math.abs(positionMs - lastPlaybackSavedPosMs) < 8_000L) {
            return
        }
        lastPlaybackSyncKey = key
        lastPlaybackSavedPosMs = positionMs

        val activeProfile = state.activeProfile ?: return

        val updatedList = activeProfile.continueWatching
            .filterNot { it.key == key }
            .toMutableList()
        if (!finished) {
            updatedList.add(
                0,
                ContinueWatchingEntry(
                    key = key,
                    mediaId = meta.id,
                    mediaType = meta.type,
                    title = meta.name,
                    poster = meta.poster,
                    background = meta.background,
                    episodeId = ep?.id,
                    season = ep?.season,
                    episode = ep?.episode,
                    episodeTitle = ep?.title,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    streamUrl = stream.url,
                    streamInfoHash = stream.infoHash,
                    streamMagnetUri = stream.magnetUri,
                    streamAddonName = stream.addonName,
                    streamName = stream.name,
                    streamTitle = stream.title,
                    updatedAtMs = System.currentTimeMillis(),
                )
            )
        }
        val updatedProfile = activeProfile.copy(
            continueWatching = updatedList.take(MAX_CONTINUE_WATCHING),
        )
        replaceProfileStateAndPersist(updatedProfile)
    }

    fun removeContinueWatching(entryKey: String) {
        val active = _uiState.value.activeProfile ?: return
        val updatedProfile = active.copy(
            continueWatching = active.continueWatching.filterNot { it.key == entryKey }
        )
        replaceProfileStateAndPersist(updatedProfile)
    }

    fun toggleFavorite(meta: MetaItem) {
        val active = _uiState.value.activeProfile ?: return
        val key = "${meta.type}:${meta.id}"
        val exists = active.favorites.any { it.uniqueKey == key }
        val updatedFavs = if (exists) {
            active.favorites.filterNot { it.uniqueKey == key }
        } else {
            (listOf(FavoriteItem.fromMetaItem(meta)) + active.favorites).take(MAX_FAVORITES)
        }
        replaceProfileStateAndPersist(active.copy(favorites = updatedFavs))
    }

    fun togglePlayerMinimized() {
        _uiState.update { it.copy(isPlayerMinimized = !it.isPlayerMinimized) }
    }

    fun openTrailer(mediaTitle: String, trailer: TrailerInfo) {
        _uiState.update { it.copy(trailerToPlay = TrailerModalData(mediaTitle, trailer)) }
    }

    fun closeTrailer() {
        _uiState.update { it.copy(trailerToPlay = null) }
    }

    fun retryP2pStream() {
        val stream = _uiState.value.activePlayerStream ?: return
        val title = _uiState.value.activePlayerTitle
        if (stream.isP2pPlayable) {
            p2pEngine.startStream(stream, title)
        }
    }

    fun closePlayer() {
        p2pEngine.stopAndClear()
        _uiState.update {
            it.copy(
                activePlayerStream = null,
                activePlayerSubtitle = null,
                activePlayerTitle = "",
                activePlayerMeta = null,
                activePlayerEpisode = null,
                activePlayerInitialSeekMs = 0L,
                isPlayerMinimized = false,
            )
        }
    }

    override fun onCleared() {
        cancelTvPairingSession(deleteRemote = true)
        p2pEngine.stopAndClear()
        super.onCleared()
    }

    // Auth & Guest Mode flows
    fun requestGuestCautionModal() {
        _uiState.update { it.copy(showGuestCautionModal = true) }
    }

    fun dismissGuestCautionModal() {
        _uiState.update { it.copy(showGuestCautionModal = false) }
    }

    fun confirmEnterGuestMode() {
        _uiState.update {
            it.copy(
                authMode = AuthSessionMode.GUEST,
                showGuestCautionModal = false,
                authErrorMessage = null,
                isProfilePickerVisible = true,
            )
        }
    }

    fun openFirebaseNoticeDialog() {
        _uiState.update { it.copy(showFirebaseNoticeDialog = true) }
    }

    fun dismissFirebaseNoticeDialog() {
        _uiState.update { it.copy(showFirebaseNoticeDialog = false) }
    }

    fun startGoogleSignIn(context: Context) {
        if (_uiState.value.isAuthLoading) return
        if (!GoogleAuthHelper.isFirebaseGoogleAuthConfigured(context)) {
            autoApproveAfterGoogleSignInCode = null
            _uiState.update {
                it.copy(
                    isAuthLoading = false,
                    isApprovingPair = false,
                    pairApprovalError = if (it.pendingPairCodeFromLink != null || it.showManualPairTvDialog) {
                        "Login Google ainda sem Web Client ID configurado neste build."
                    } else {
                        it.pairApprovalError
                    },
                    showFirebaseNoticeDialog = true,
                    authErrorMessage = "Login Google ainda sem Web Client ID configurado neste build. Você pode entrar como Convidado ou configurar no AI Studio.",
                )
            }
            return
        }
        val wasGuest = _uiState.value.authMode == AuthSessionMode.GUEST
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAuthLoading = true,
                    authErrorMessage = null,
                    showGuestCautionModal = false,
                )
            }
            val result = GoogleAuthHelper.onGoogleSignInClicked(context)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            authMode = AuthSessionMode.GOOGLE,
                            accountUid = user.uid,
                            accountEmail = user.email ?: user.displayName,
                            isAuthLoading = false,
                            authErrorMessage = null,
                            isProfilePickerVisible = if (wasGuest) it.isProfilePickerVisible else true,
                            cloudSyncMessage = if (wasGuest) "Migrando dados do Modo Convidado..." else "Conectado com sucesso!",
                        )
                    }
                    pullCloudDataForUser(user.uid, migrateLocalIfCloudEmpty = true, preferLocalWhenGuest = wasGuest)
                    val pendingPair = autoApproveAfterGoogleSignInCode
                    if (pendingPair != null) {
                        autoApproveAfterGoogleSignInCode = null
                        approvePairingWithUser(pendingPair, user)
                    }
                },
                onFailure = { err ->
                    autoApproveAfterGoogleSignInCode = null
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            isApprovingPair = false,
                            pairApprovalError = if (it.pendingPairCodeFromLink != null || it.showManualPairTvDialog) {
                                err.message ?: "Não foi possível entrar com o Google para autorizar a TV."
                            } else {
                                it.pairApprovalError
                            },
                            authErrorMessage = err.message ?: "Não foi possível entrar com o Google.",
                        )
                    }
                },
            )
        }
    }

    fun signOutOrSwitchAccount(context: Context) {
        viewModelScope.launch {
            val currentMode = _uiState.value.authMode
            if (currentMode == AuthSessionMode.GOOGLE) {
                GoogleAuthHelper.signOutGoogle(context)
            }
            if (currentMode == AuthSessionMode.PAIRED_TV) {
                storageRepository.clearPairedTvAccount()
            }
            stopAllCloudListeners()
            activePairedSyncToken = null
            activeSyncVaultId = null
            activeTvSyncTokens = emptyList()
            cancelTvPairingSession(deleteRemote = true)
            closePlayer()
            closeSettings()
            closeMediaDetail()
            _uiState.update {
                it.copy(
                    authMode = AuthSessionMode.UNDECIDED,
                    accountUid = null,
                    accountEmail = null,
                    isProfilePickerVisible = false,
                    isCloudSynced = false,
                    lastCloudSyncAtMs = null,
                    cloudSyncMessage = null,
                    authErrorMessage = null,
                )
            }
        }
    }

    // TV QR Code Pairing (TV listener + Phone confirmation / manual authorization)
    fun startTvPairingSession() {
        val oldCode = _uiState.value.tvPairingCode
        tvPairingListenJob?.cancel()
        val newCode = TvPairingRepository.generatePairingCode()
        _uiState.update {
            it.copy(
                tvPairingCode = newCode,
                tvPairingStatusMessage = "Criando sessão de pareamento...",
                isTvPairingLoading = true,
                tvPairingError = null,
            )
        }
        tvPairingListenJob = viewModelScope.launch {
            if (!oldCode.isNullOrBlank()) {
                tvPairingRepository.deletePairingSession(oldCode)
            }
            val createResult = tvPairingRepository.createPendingSession(newCode)
            if (createResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isTvPairingLoading = false,
                        tvPairingError = createResult.exceptionOrNull()?.message
                            ?: "Erro ao criar código de pareamento.",
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isTvPairingLoading = false,
                    tvPairingStatusMessage = "Aguardando confirmação no celular...",
                    tvPairingError = null,
                )
            }
            tvPairingRepository.observePairingSession(newCode).collect { snap ->
                when (snap) {
                    TvPairingSnapshot.Pending -> {
                        _uiState.update {
                            it.copy(
                                tvPairingStatusMessage = "Aguardando confirmação no celular...",
                                tvPairingError = null,
                            )
                        }
                    }
                    is TvPairingSnapshot.Approved -> {
                        val account = snap.account
                        activePairedSyncToken = account.syncToken
                        activeSyncVaultId = account.syncId
                        storageRepository.savePairedTvAccount(account)
                        tvPairingRepository.deletePairingSession(newCode)
                        _uiState.update {
                            it.copy(
                                authMode = AuthSessionMode.PAIRED_TV,
                                accountUid = account.uid,
                                accountEmail = account.email ?: account.displayName ?: "TV Pareada",
                                isProfilePickerVisible = true,
                                showGuestCautionModal = false,
                                tvPairingCode = null,
                                tvPairingStatusMessage = null,
                                tvPairingError = null,
                                isTvPairingLoading = false,
                                isSyncingCloud = snap.payload == null,
                                isCloudSynced = snap.payload != null,
                                lastCloudSyncAtMs = if (snap.payload != null) System.currentTimeMillis() else it.lastCloudSyncAtMs,
                                cloudSyncMessage = if (snap.payload != null) {
                                    "🟢 Sincronizado na Nuvem (${account.email ?: account.displayName ?: "TV"})"
                                } else {
                                    "Baixando dados da conta ${account.email ?: account.displayName ?: ""}...".trim()
                                },
                            )
                        }
                        if (snap.payload != null) {
                            applyRemoteCloudBundle(snap.payload, preserveLocalTvInterfaceMode = true)
                        }
                        val vaultId = account.syncId
                        val bridgeToken = account.syncToken
                        if (!vaultId.isNullOrBlank()) {
                            pullAndObserveVaultForTv(
                                syncId = vaultId,
                                fallbackBridgeToken = bridgeToken,
                                skipInitialFetchIfApplied = snap.payload != null,
                            )
                        } else if (!bridgeToken.isNullOrBlank()) {
                            pullAndObserveBridgeForTv(bridgeToken, skipInitialFetchIfApplied = snap.payload != null)
                        } else {
                            val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                            if (currentUser != null && currentUser.uid == account.uid) {
                                pullCloudDataForUser(account.uid, migrateLocalIfCloudEmpty = false)
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isSyncingCloud = false,
                                        isCloudSynced = true,
                                        lastCloudSyncAtMs = System.currentTimeMillis(),
                                        cloudSyncMessage = "🟢 TV conectada à conta ${account.email ?: account.displayName ?: ""}".trim(),
                                    )
                                }
                            }
                        }
                        tvPairingListenJob?.cancel()
                    }
                    TvPairingSnapshot.Expired -> {
                        tvPairingRepository.deletePairingSession(newCode)
                        _uiState.update {
                            it.copy(
                                tvPairingError = "Este código expirou. Toque em 'Novo código' para gerar outro.",
                                tvPairingStatusMessage = null,
                            )
                        }
                    }
                    is TvPairingSnapshot.Error -> {
                        _uiState.update {
                            it.copy(
                                tvPairingError = snap.message,
                                tvPairingStatusMessage = null,
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelTvPairingSession(deleteRemote: Boolean = false) {
        val activeCode = _uiState.value.tvPairingCode
        tvPairingListenJob?.cancel()
        tvPairingListenJob = null
        if (deleteRemote && !activeCode.isNullOrBlank()) {
            viewModelScope.launch {
                tvPairingRepository.deletePairingSession(activeCode)
            }
        }
        _uiState.update {
            it.copy(
                tvPairingCode = null,
                tvPairingStatusMessage = null,
                isTvPairingLoading = false,
                tvPairingError = null,
            )
        }
    }

    fun onPairingDeepLinkReceived(rawCode: String?) {
        val normalized = TvPairingRepository.normalizePairingCode(rawCode) ?: return
        _uiState.update {
            it.copy(
                pendingPairCodeFromLink = normalized,
                pairApprovalMessage = null,
                pairApprovalError = null,
                isApprovingPair = false,
            )
        }
    }

    fun dismissPairingConfirmModal() {
        autoApproveAfterGoogleSignInCode = null
        _uiState.update {
            it.copy(
                pendingPairCodeFromLink = null,
                pairApprovalMessage = null,
                pairApprovalError = null,
                isApprovingPair = false,
            )
        }
    }

    fun openManualConnectTvDialog() {
        _uiState.update {
            it.copy(
                showManualPairTvDialog = true,
                pairApprovalMessage = null,
                pairApprovalError = null,
                isApprovingPair = false,
            )
        }
    }

    fun dismissManualConnectTvDialog() {
        autoApproveAfterGoogleSignInCode = null
        _uiState.update {
            it.copy(
                showManualPairTvDialog = false,
                pairApprovalMessage = null,
                pairApprovalError = null,
                isApprovingPair = false,
            )
        }
    }

    fun confirmApprovePairing(context: Context, rawCode: String) {
        val normalized = TvPairingRepository.normalizePairingCode(rawCode)
        if (normalized == null) {
            _uiState.update {
                it.copy(pairApprovalError = "Código inválido. Digite os 6 caracteres exibidos na TV.")
            }
            return
        }
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (currentUser != null) {
            approvePairingWithUser(normalized, currentUser)
        } else {
            autoApproveAfterGoogleSignInCode = normalized
            _uiState.update {
                it.copy(
                    isApprovingPair = true,
                    pairApprovalError = null,
                    pairApprovalMessage = null,
                )
            }
            startGoogleSignIn(context)
        }
    }

    private fun approvePairingWithUser(code: String, user: com.google.firebase.auth.FirebaseUser) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isApprovingPair = true,
                    pairApprovalError = null,
                    pairApprovalMessage = "Enviando todos os dados da conta para a nuvem...",
                )
            }
            val syncToken = TvPairingRepository.generateSyncToken()
            val syncId = activeSyncVaultId?.takeIf { it.length >= 32 } ?: TvPairingRepository.generateSyncToken()
            activeSyncVaultId = syncId
            val updatedTokens = (listOf(syncToken) + activeTvSyncTokens).distinct().take(8)
            val s = _uiState.value
            val nowMs = System.currentTimeMillis()
            lastAppliedCloudUpdatedMs = maxOf(lastAppliedCloudUpdatedMs, nowMs)

            // 1. Push full account snapshot to users/{uid}/appData/state & profiles FIRST
            val cloudPush = cloudSyncRepository.migrateGuestToCloud(
                uid = user.uid,
                addons = s.addons,
                language = s.language,
                useCorsProxy = s.useCorsProxy,
                corsProxyPrefix = s.corsProxyPrefix,
                profiles = s.profiles,
                activeProfileId = s.activeProfileId,
                themePreferences = s.themePreferences,
                advancedSettings = s.advancedSettings,
                tvSyncTokens = updatedTokens,
                syncId = syncId,
            )
            if (cloudPush.isFailure) {
                _uiState.update {
                    it.copy(
                        isApprovingPair = false,
                        pairApprovalError = cloudPush.exceptionOrNull()?.message
                            ?: "Erro ao enviar dados da conta antes de conectar a TV.",
                    )
                }
                return@launch
            }

            // 2. Create/update bidirectional sync_vault/{syncId} and tv_bridges/{syncToken}
            val vaultRes = cloudSyncRepository.saveSyncVaultBundle(
                syncId = syncId,
                ownerUid = user.uid,
                addons = s.addons,
                language = s.language,
                useCorsProxy = s.useCorsProxy,
                corsProxyPrefix = s.corsProxyPrefix,
                activeProfileId = s.activeProfileId,
                profiles = s.profiles,
                themePreferences = s.themePreferences,
                advancedSettings = s.advancedSettings,
                clientUpdatedAtMs = nowMs,
                allowCreate = true,
            )
            val bridgeCreate = cloudSyncRepository.saveBridgeBundle(
                syncToken = syncToken,
                uid = user.uid,
                addons = s.addons,
                language = s.language,
                useCorsProxy = s.useCorsProxy,
                corsProxyPrefix = s.corsProxyPrefix,
                activeProfileId = s.activeProfileId,
                profiles = s.profiles,
                themePreferences = s.themePreferences,
                advancedSettings = s.advancedSettings,
                clientUpdatedAtMs = nowMs,
                allowCreate = true,
            )
            if (vaultRes.isFailure && bridgeCreate.isFailure) {
                _uiState.update {
                    it.copy(
                        isApprovingPair = false,
                        pairApprovalError = vaultRes.exceptionOrNull()?.message
                            ?: bridgeCreate.exceptionOrNull()?.message
                            ?: "Erro ao criar canal de sincronização da TV.",
                    )
                }
                return@launch
            }

            activeTvSyncTokens = updatedTokens
            startPhoneVaultListener(user.uid, syncId)
            startPhoneBridgeListener(user.uid, syncToken)

            // 3. Approve tv_pairing/{code} with syncId, syncToken, and full payload for instant TV overwrite
            val fullPayload = cloudSyncRepository.buildPairingPayloadMap(
                addons = s.addons,
                language = s.language,
                useCorsProxy = s.useCorsProxy,
                corsProxyPrefix = s.corsProxyPrefix,
                activeProfileId = s.activeProfileId,
                profiles = s.profiles,
                themePreferences = s.themePreferences,
                advancedSettings = s.advancedSettings,
                clientUpdatedAtMs = nowMs,
            )
            val result = tvPairingRepository.approvePairingSession(
                code = code,
                user = user,
                syncToken = syncToken,
                syncId = syncId,
                payload = fullPayload,
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isApprovingPair = false,
                            isCloudSynced = true,
                            lastCloudSyncAtMs = System.currentTimeMillis(),
                            cloudSyncMessage = "🟢 Sincronizado na Nuvem",
                            pairApprovalError = null,
                            pairApprovalMessage = "Smart TV ($code) conectada com sucesso à conta ${user.email ?: user.displayName ?: "Google"}! Addons, perfis, favoritos e configurações sincronizados em tempo real.",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isApprovingPair = false,
                            pairApprovalError = err.message ?: "Não foi possível autorizar a TV.",
                        )
                    }
                },
            )
        }
    }

    fun syncCloudNow() {
        val state = _uiState.value
        val uid = state.accountUid ?: return
        val pairedVaultId = activeSyncVaultId
        val pairedToken = activePairedSyncToken
        if (state.authMode == AuthSessionMode.PAIRED_TV) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSyncingCloud = true, cloudSyncMessage = "Forçando sincronização...") }
                val nowMs = System.currentTimeMillis()
                lastAppliedCloudUpdatedMs = maxOf(lastAppliedCloudUpdatedMs, nowMs)
                var syncRes: Result<Unit> = Result.failure(IllegalStateException("Canal de sincronização indisponível."))
                if (!pairedVaultId.isNullOrBlank()) {
                    // Check if phone pushed something newer before overwriting, else push local edits
                    val remoteRes = cloudSyncRepository.loadSyncVaultSnapshot(pairedVaultId)
                    val remote = remoteRes.getOrNull()
                    if (remote != null && remote.clientUpdatedAtMs > lastAppliedCloudUpdatedMs) {
                        applyRemoteCloudBundle(remote, preserveLocalTvInterfaceMode = true)
                        syncRes = Result.success(Unit)
                    } else {
                        syncRes = cloudSyncRepository.saveSyncVaultBundle(
                            syncId = pairedVaultId,
                            ownerUid = uid,
                            addons = state.addons,
                            language = state.language,
                            useCorsProxy = state.useCorsProxy,
                            corsProxyPrefix = state.corsProxyPrefix,
                            activeProfileId = state.activeProfileId,
                            profiles = state.profiles,
                            themePreferences = state.themePreferences,
                            advancedSettings = state.advancedSettings,
                            clientUpdatedAtMs = nowMs,
                            allowCreate = false,
                        )
                    }
                }
                if (syncRes.isFailure && !pairedToken.isNullOrBlank()) {
                    syncRes = cloudSyncRepository.saveBridgeBundle(
                        syncToken = pairedToken,
                        uid = uid,
                        addons = state.addons,
                        language = state.language,
                        useCorsProxy = state.useCorsProxy,
                        corsProxyPrefix = state.corsProxyPrefix,
                        activeProfileId = state.activeProfileId,
                        profiles = state.profiles,
                        themePreferences = state.themePreferences,
                        advancedSettings = state.advancedSettings,
                        clientUpdatedAtMs = nowMs,
                        allowCreate = false,
                    )
                }
                _uiState.update {
                    it.copy(
                        isSyncingCloud = false,
                        isCloudSynced = syncRes.isSuccess,
                        lastCloudSyncAtMs = if (syncRes.isSuccess) System.currentTimeMillis() else it.lastCloudSyncAtMs,
                        cloudSyncMessage = syncRes.fold(
                            onSuccess = { "🟢 Sincronizado na Nuvem ✓" },
                            onFailure = { err -> err.message ?: "Falha na sincronização." },
                        ),
                    )
                }
            }
            return
        }
        if (state.authMode != AuthSessionMode.GOOGLE) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true, cloudSyncMessage = "Forçando sincronização...") }
            val nowMs = System.currentTimeMillis()
            lastAppliedCloudUpdatedMs = maxOf(lastAppliedCloudUpdatedMs, nowMs)
            val syncId = activeSyncVaultId?.takeIf { it.length >= 32 } ?: TvPairingRepository.generateSyncToken()
            activeSyncVaultId = syncId
            val res = cloudSyncRepository.migrateGuestToCloud(
                uid = uid,
                addons = state.addons,
                language = state.language,
                useCorsProxy = state.useCorsProxy,
                corsProxyPrefix = state.corsProxyPrefix,
                profiles = state.profiles,
                activeProfileId = state.activeProfileId,
                themePreferences = state.themePreferences,
                advancedSettings = state.advancedSettings,
                tvSyncTokens = activeTvSyncTokens,
                syncId = syncId,
            )
            cloudSyncRepository.saveSyncVaultBundle(
                syncId = syncId,
                ownerUid = uid,
                addons = state.addons,
                language = state.language,
                useCorsProxy = state.useCorsProxy,
                corsProxyPrefix = state.corsProxyPrefix,
                activeProfileId = state.activeProfileId,
                profiles = state.profiles,
                themePreferences = state.themePreferences,
                advancedSettings = state.advancedSettings,
                clientUpdatedAtMs = nowMs,
                allowCreate = true,
            )
            activeTvSyncTokens.forEach { token ->
                cloudSyncRepository.saveBridgeBundle(
                    syncToken = token,
                    uid = uid,
                    addons = state.addons,
                    language = state.language,
                    useCorsProxy = state.useCorsProxy,
                    corsProxyPrefix = state.corsProxyPrefix,
                    activeProfileId = state.activeProfileId,
                    profiles = state.profiles,
                    themePreferences = state.themePreferences,
                    advancedSettings = state.advancedSettings,
                    clientUpdatedAtMs = nowMs,
                    allowCreate = true,
                )
            }
            _uiState.update {
                it.copy(
                    isSyncingCloud = false,
                    isCloudSynced = res.isSuccess,
                    lastCloudSyncAtMs = if (res.isSuccess) System.currentTimeMillis() else it.lastCloudSyncAtMs,
                    cloudSyncMessage = res.fold(
                        onSuccess = { "🟢 Sincronizado na Nuvem ✓" },
                        onFailure = { err -> err.message ?: "Falha na sincronização." },
                    ),
                )
            }
        }
    }

    private fun stopAllCloudListeners() {
        cloudAppDataListenJob?.cancel()
        cloudAppDataListenJob = null
        cloudVaultListenJob?.cancel()
        cloudVaultListenJob = null
        phoneBridgeListenJobs.values.forEach { it.cancel() }
        phoneBridgeListenJobs.clear()
    }

    private fun startPhoneAppDataListener(uid: String) {
        cloudAppDataListenJob?.cancel()
        cloudAppDataListenJob = viewModelScope.launch {
            cloudSyncRepository.observeAppData(uid).collect { remote ->
                if (!remote.syncId.isNullOrBlank() && activeSyncVaultId.isNullOrBlank()) {
                    activeSyncVaultId = remote.syncId
                    startPhoneVaultListener(uid, remote.syncId)
                }
                if (remote.tvSyncTokens.isNotEmpty()) {
                    val mergedTokens = (activeTvSyncTokens + remote.tvSyncTokens).distinct().take(8)
                    activeTvSyncTokens = mergedTokens
                    mergedTokens.forEach { token -> startPhoneBridgeListener(uid, token) }
                }
                if (remote.clientOriginId == cloudSyncRepository.clientOriginId) return@collect
                if (remote.clientUpdatedAtMs > 0L && remote.clientUpdatedAtMs <= lastAppliedCloudUpdatedMs) return@collect
                applyRemoteCloudBundle(remote, preserveLocalTvInterfaceMode = false)
            }
        }
    }

    private fun startPhoneVaultListener(uid: String, syncId: String) {
        if (cloudVaultListenJob?.isActive == true) return
        cloudVaultListenJob = viewModelScope.launch {
            cloudSyncRepository.observeSyncVault(syncId).collect { remote ->
                if (remote.clientOriginId == cloudSyncRepository.clientOriginId) return@collect
                if (remote.clientUpdatedAtMs > 0L && remote.clientUpdatedAtMs <= lastAppliedCloudUpdatedMs) return@collect
                applyRemoteCloudBundle(remote, preserveLocalTvInterfaceMode = false)
                val s = _uiState.value
                cloudSyncRepository.saveAppData(
                    uid = uid,
                    addons = s.addons,
                    language = s.language,
                    useCorsProxy = s.useCorsProxy,
                    corsProxyPrefix = s.corsProxyPrefix,
                    activeProfileId = s.activeProfileId,
                    profiles = s.profiles,
                    themePreferences = s.themePreferences,
                    advancedSettings = s.advancedSettings,
                    tvSyncTokens = activeTvSyncTokens,
                    syncId = syncId,
                    clientUpdatedAtMs = remote.clientUpdatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                )
            }
        }
    }

    private fun startPhoneBridgeListener(uid: String, syncToken: String) {
        if (phoneBridgeListenJobs[syncToken]?.isActive == true) return
        phoneBridgeListenJobs[syncToken] = viewModelScope.launch {
            cloudSyncRepository.observeBridgeBundle(syncToken).collect { remote ->
                if (remote.clientOriginId == cloudSyncRepository.clientOriginId) return@collect
                if (remote.clientUpdatedAtMs > 0L && remote.clientUpdatedAtMs <= lastAppliedCloudUpdatedMs) return@collect
                applyRemoteCloudBundle(remote, preserveLocalTvInterfaceMode = false)
                val s = _uiState.value
                cloudSyncRepository.saveAppData(
                    uid = uid,
                    addons = s.addons,
                    language = s.language,
                    useCorsProxy = s.useCorsProxy,
                    corsProxyPrefix = s.corsProxyPrefix,
                    activeProfileId = s.activeProfileId,
                    profiles = s.profiles,
                    themePreferences = s.themePreferences,
                    advancedSettings = s.advancedSettings,
                    tvSyncTokens = activeTvSyncTokens,
                    syncId = activeSyncVaultId,
                    clientUpdatedAtMs = remote.clientUpdatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                )
            }
        }
    }

    private fun pullAndObserveVaultForTv(
        syncId: String,
        fallbackBridgeToken: String? = null,
        skipInitialFetchIfApplied: Boolean = false,
    ) {
        stopAllCloudListeners()
        viewModelScope.launch {
            if (!skipInitialFetchIfApplied) {
                _uiState.update { it.copy(isSyncingCloud = true) }
                val result = cloudSyncRepository.loadSyncVaultSnapshot(syncId)
                result.fold(
                    onSuccess = { remote ->
                        if (remote != null) {
                            applyRemoteCloudBundle(remote, preserveLocalTvInterfaceMode = true)
                        } else if (!fallbackBridgeToken.isNullOrBlank()) {
                            pullAndObserveBridgeForTv(fallbackBridgeToken, skipInitialFetchIfApplied = false)
                            return@launch
                        } else {
                            _uiState.update {
                                it.copy(
                                    isSyncingCloud = false,
                                    isCloudSynced = false,
                                    cloudSyncMessage = "Aguardando dados iniciais do celular...",
                                )
                            }
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isSyncingCloud = false,
                                cloudSyncMessage = err.message ?: "Modo offline temporário na TV.",
                            )
                        }
                    },
                )
            }
            // Start real-time listener on sync_vault/{syncId}
            cloudVaultListenJob = viewModelScope.launch {
                cloudSyncRepository.observeSyncVault(syncId).collect { liveRemote ->
                    if (liveRemote.clientOriginId == cloudSyncRepository.clientOriginId) return@collect
                    if (liveRemote.clientUpdatedAtMs > 0L && liveRemote.clientUpdatedAtMs <= lastAppliedCloudUpdatedMs) return@collect
                    applyRemoteCloudBundle(liveRemote, preserveLocalTvInterfaceMode = true)
                }
            }
            if (!fallbackBridgeToken.isNullOrBlank()) {
                cloudAppDataListenJob = viewModelScope.launch {
                    cloudSyncRepository.observeBridgeBundle(fallbackBridgeToken).collect { liveRemote ->
                        if (liveRemote.clientOriginId == cloudSyncRepository.clientOriginId) return@collect
                        if (liveRemote.clientUpdatedAtMs > 0L && liveRemote.clientUpdatedAtMs <= lastAppliedCloudUpdatedMs) return@collect
                        applyRemoteCloudBundle(liveRemote, preserveLocalTvInterfaceMode = true)
                    }
                }
            }
        }
    }

    private fun pullAndObserveBridgeForTv(
        syncToken: String,
        skipInitialFetchIfApplied: Boolean = false,
    ) {
        stopAllCloudListeners()
        viewModelScope.launch {
            if (!skipInitialFetchIfApplied) {
                _uiState.update { it.copy(isSyncingCloud = true) }
                val result = cloudSyncRepository.loadBridgeSnapshot(syncToken)
                result.fold(
                    onSuccess = { remote ->
                        if (remote != null) {
                            applyRemoteCloudBundle(remote, preserveLocalTvInterfaceMode = true)
                        } else {
                            _uiState.update {
                                it.copy(
                                    isSyncingCloud = false,
                                    cloudSyncMessage = "Aguardando dados iniciais do celular...",
                                )
                            }
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isSyncingCloud = false,
                                cloudSyncMessage = err.message ?: "Modo offline temporário na TV.",
                            )
                        }
                    },
                )
            }
            cloudAppDataListenJob = viewModelScope.launch {
                cloudSyncRepository.observeBridgeBundle(syncToken).collect { liveRemote ->
                    if (liveRemote.clientOriginId == cloudSyncRepository.clientOriginId) return@collect
                    if (liveRemote.clientUpdatedAtMs > 0L && liveRemote.clientUpdatedAtMs <= lastAppliedCloudUpdatedMs) return@collect
                    applyRemoteCloudBundle(liveRemote, preserveLocalTvInterfaceMode = true)
                }
            }
        }
    }

    private fun pullCloudDataForUser(
        uid: String,
        migrateLocalIfCloudEmpty: Boolean,
        preferLocalWhenGuest: Boolean = false,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true) }
            val snapResult = cloudSyncRepository.loadCloudSnapshot(uid)
            snapResult.fold(
                onSuccess = { snap ->
                    val localState = _uiState.value
                    val hasCloud = snap.appData != null && (snap.profiles.isNotEmpty() || snap.appData.profiles.isNotEmpty())
                    val resolvedVaultId = snap.appData?.syncId?.takeIf { it.length >= 32 }
                        ?: activeSyncVaultId?.takeIf { it.length >= 32 }
                        ?: TvPairingRepository.generateSyncToken()
                    activeSyncVaultId = resolvedVaultId

                    val existingTokens = snap.appData?.tvSyncTokens.orEmpty()
                    if (existingTokens.isNotEmpty()) {
                        activeTvSyncTokens = (activeTvSyncTokens + existingTokens).distinct().take(8)
                        activeTvSyncTokens.forEach { token -> startPhoneBridgeListener(uid, token) }
                    }

                    if (preferLocalWhenGuest || (!hasCloud && migrateLocalIfCloudEmpty)) {
                        val pushRes = cloudSyncRepository.migrateGuestToCloud(
                            uid = uid,
                            addons = localState.addons,
                            language = localState.language,
                            useCorsProxy = localState.useCorsProxy,
                            corsProxyPrefix = localState.corsProxyPrefix,
                            profiles = localState.profiles,
                            activeProfileId = localState.activeProfileId,
                            themePreferences = localState.themePreferences,
                            advancedSettings = localState.advancedSettings,
                            tvSyncTokens = activeTvSyncTokens,
                            syncId = resolvedVaultId,
                        )
                        cloudSyncRepository.saveSyncVaultBundle(
                            syncId = resolvedVaultId,
                            ownerUid = uid,
                            addons = localState.addons,
                            language = localState.language,
                            useCorsProxy = localState.useCorsProxy,
                            corsProxyPrefix = localState.corsProxyPrefix,
                            activeProfileId = localState.activeProfileId,
                            profiles = localState.profiles,
                            themePreferences = localState.themePreferences,
                            advancedSettings = localState.advancedSettings,
                            allowCreate = true,
                        )
                        _uiState.update {
                            it.copy(
                                isSyncingCloud = false,
                                isCloudSynced = pushRes.isSuccess,
                                lastCloudSyncAtMs = if (pushRes.isSuccess) System.currentTimeMillis() else it.lastCloudSyncAtMs,
                                cloudSyncMessage = if (pushRes.isSuccess) {
                                    "🟢 Sincronizado na Nuvem ✓"
                                } else {
                                    pushRes.exceptionOrNull()?.message
                                },
                            )
                        }
                    } else if (hasCloud) {
                        val cloudApp = snap.appData!!
                        applyRemoteCloudBundle(
                            remote = cloudApp,
                            profilesOverride = snap.profiles.ifEmpty { cloudApp.profiles },
                            preserveLocalTvInterfaceMode = false,
                        )
                        cloudSyncRepository.saveSyncVaultBundle(
                            syncId = resolvedVaultId,
                            ownerUid = uid,
                            addons = _uiState.value.addons,
                            language = _uiState.value.language,
                            useCorsProxy = _uiState.value.useCorsProxy,
                            corsProxyPrefix = _uiState.value.corsProxyPrefix,
                            activeProfileId = _uiState.value.activeProfileId,
                            profiles = _uiState.value.profiles,
                            themePreferences = _uiState.value.themePreferences,
                            advancedSettings = _uiState.value.advancedSettings,
                            allowCreate = true,
                        )
                    } else {
                        _uiState.update { it.copy(isSyncingCloud = false) }
                    }
                    startPhoneAppDataListener(uid)
                    startPhoneVaultListener(uid, resolvedVaultId)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSyncingCloud = false,
                            cloudSyncMessage = err.message ?: "Modo offline temporário.",
                        )
                    }
                },
            )
        }
    }

    private suspend fun applyRemoteCloudBundle(
        remote: com.example.data.firebase.CloudAppData,
        profilesOverride: List<ViewingProfile>? = null,
        preserveLocalTvInterfaceMode: Boolean,
    ) {
        val localState = _uiState.value
        val previousAddons = localState.addons
        val mergedAddons = remote.addons.map { addon ->
            if (LEGACY_KING_CINE_MANIFEST_URLS.any { it.equals(addon.manifestUrl, ignoreCase = true) }) {
                storageRepository.defaultKingCineAddon().copy(isEnabled = addon.isEnabled)
            } else {
                addon
            }
        }.toMutableList()
        if (mergedAddons.none { isKydraWebAddon(it) }) {
            val insertAt = mergedAddons.indexOfLast { isFenixFlixAddon(it) || isKingCineAddon(it) }
                .let { if (it >= 0) it + 1 else 0 }
            mergedAddons.add(insertAt, storageRepository.defaultKydraWebAddon())
        }
        if (mergedAddons.none { isKingCineAddon(it) }) {
            mergedAddons.add(0, storageRepository.defaultKingCineAddon())
        }
        if (mergedAddons.none { isFenixFlixAddon(it) }) {
            mergedAddons.add(0, storageRepository.defaultFenixFlixAddon())
        }
        if (mergedAddons.none { it.manifestUrl.equals(CINEMETA_MANIFEST_URL, true) }) {
            mergedAddons.add(storageRepository.defaultCinemetaAddon())
        }

        val incomingProfiles = (profilesOverride ?: remote.profiles).ifEmpty { localState.profiles }
        val nextProfileId = remote.activeProfileId
            .takeIf { id -> incomingProfiles.any { it.id == id } }
            ?: incomingProfiles.first().id

        // Apply remote active favorites/continueWatching/themeColors directly when present
        val finalProfiles = incomingProfiles.map { profile ->
            if (profile.id == nextProfileId) {
                profile.copy(
                    favorites = if (remote.favorites.isNotEmpty()) remote.favorites else profile.favorites,
                    continueWatching = if (remote.continueWatching.isNotEmpty()) remote.continueWatching else profile.continueWatching,
                    themePreferences = remote.themeColors ?: profile.themePreferences,
                )
            } else {
                profile
            }
        }
        val nextTheme = remote.themeColors
            ?: finalProfiles.firstOrNull { it.id == nextProfileId }?.themePreferences
            ?: localState.themePreferences

        val nextSettings = remote.settings?.let { cloudSettings ->
            if (preserveLocalTvInterfaceMode && localState.advancedSettings.interfaceMode != com.example.data.model.DeviceInterfaceMode.MOBILE) {
                cloudSettings.copy(interfaceMode = localState.advancedSettings.interfaceMode)
            } else {
                cloudSettings
            }
        } ?: localState.advancedSettings

        if (remote.clientUpdatedAtMs > 0L) {
            lastAppliedCloudUpdatedMs = maxOf(lastAppliedCloudUpdatedMs, remote.clientUpdatedAtMs)
        }

        apiClient.useCorsProxy = remote.useCorsProxy
        apiClient.corsProxyPrefix = remote.corsProxyPrefix

        _uiState.update {
            it.copy(
                addons = mergedAddons,
                language = remote.language,
                useCorsProxy = remote.useCorsProxy,
                corsProxyPrefix = remote.corsProxyPrefix,
                profiles = finalProfiles,
                activeProfileId = nextProfileId,
                themePreferences = nextTheme,
                advancedSettings = nextSettings,
                isSyncingCloud = false,
                isCloudSynced = true,
                lastCloudSyncAtMs = System.currentTimeMillis(),
                cloudSyncMessage = "🟢 Sincronizado na Nuvem ✓",
            )
        }
        storageRepository.saveAddons(mergedAddons)
        storageRepository.saveLanguage(remote.language)
        storageRepository.saveCorsProxySettings(remote.useCorsProxy, remote.corsProxyPrefix)
        storageRepository.saveProfiles(finalProfiles)
        storageRepository.saveActiveProfileId(nextProfileId)
        storageRepository.saveThemePreferences(nextTheme)
        storageRepository.saveAdvancedSettings(nextSettings)

        if (previousAddons != mergedAddons || localState.catalogSections.isEmpty()) {
            loadCatalogsForCurrentState()
        }
    }

    private fun scheduleCloudAppDataSync() {
        val state = _uiState.value
        val uid = state.accountUid ?: return
        val vaultId = activeSyncVaultId
        val pairedToken = activePairedSyncToken
        val isGoogle = state.authMode == AuthSessionMode.GOOGLE
        val isPairedTv = state.authMode == AuthSessionMode.PAIRED_TV && (!vaultId.isNullOrBlank() || !pairedToken.isNullOrBlank())
        if (!isGoogle && !isPairedTv) return

        cloudSyncAppDataJob?.cancel()
        cloudSyncAppDataJob = viewModelScope.launch {
            delay(1_500L) // 1.5s debounce to avoid cloud write storms & loops
            val s = _uiState.value
            val nowMs = System.currentTimeMillis()
            lastAppliedCloudUpdatedMs = maxOf(lastAppliedCloudUpdatedMs, nowMs)

            if (isGoogle) {
                cloudSyncRepository.saveAppData(
                    uid = uid,
                    addons = s.addons,
                    language = s.language,
                    useCorsProxy = s.useCorsProxy,
                    corsProxyPrefix = s.corsProxyPrefix,
                    activeProfileId = s.activeProfileId,
                    profiles = s.profiles,
                    themePreferences = s.themePreferences,
                    advancedSettings = s.advancedSettings,
                    tvSyncTokens = activeTvSyncTokens,
                    syncId = vaultId,
                    clientUpdatedAtMs = nowMs,
                )
                if (!vaultId.isNullOrBlank()) {
                    cloudSyncRepository.saveSyncVaultBundle(
                        syncId = vaultId,
                        ownerUid = uid,
                        addons = s.addons,
                        language = s.language,
                        useCorsProxy = s.useCorsProxy,
                        corsProxyPrefix = s.corsProxyPrefix,
                        activeProfileId = s.activeProfileId,
                        profiles = s.profiles,
                        themePreferences = s.themePreferences,
                        advancedSettings = s.advancedSettings,
                        clientUpdatedAtMs = nowMs,
                        allowCreate = true,
                    )
                }
                activeTvSyncTokens.forEach { token ->
                    cloudSyncRepository.saveBridgeBundle(
                        syncToken = token,
                        uid = uid,
                        addons = s.addons,
                        language = s.language,
                        useCorsProxy = s.useCorsProxy,
                        corsProxyPrefix = s.corsProxyPrefix,
                        activeProfileId = s.activeProfileId,
                        profiles = s.profiles,
                        themePreferences = s.themePreferences,
                        advancedSettings = s.advancedSettings,
                        clientUpdatedAtMs = nowMs,
                        allowCreate = false,
                    )
                }
            } else if (isPairedTv) {
                if (!vaultId.isNullOrBlank()) {
                    cloudSyncRepository.saveSyncVaultBundle(
                        syncId = vaultId,
                        ownerUid = uid,
                        addons = s.addons,
                        language = s.language,
                        useCorsProxy = s.useCorsProxy,
                        corsProxyPrefix = s.corsProxyPrefix,
                        activeProfileId = s.activeProfileId,
                        profiles = s.profiles,
                        themePreferences = s.themePreferences,
                        advancedSettings = s.advancedSettings,
                        clientUpdatedAtMs = nowMs,
                        allowCreate = false,
                    )
                }
                if (!pairedToken.isNullOrBlank()) {
                    cloudSyncRepository.saveBridgeBundle(
                        syncToken = pairedToken,
                        uid = uid,
                        addons = s.addons,
                        language = s.language,
                        useCorsProxy = s.useCorsProxy,
                        corsProxyPrefix = s.corsProxyPrefix,
                        activeProfileId = s.activeProfileId,
                        profiles = s.profiles,
                        themePreferences = s.themePreferences,
                        advancedSettings = s.advancedSettings,
                        clientUpdatedAtMs = nowMs,
                        allowCreate = false,
                    )
                }
            }
            _uiState.update {
                it.copy(
                    isCloudSynced = true,
                    lastCloudSyncAtMs = System.currentTimeMillis(),
                    cloudSyncMessage = "🟢 Sincronizado na Nuvem ✓",
                )
            }
        }
    }

    private fun scheduleCloudProfileSync(profile: ViewingProfile) {
        val state = _uiState.value
        val uid = state.accountUid ?: return
        val isGoogle = state.authMode == AuthSessionMode.GOOGLE
        val isPairedTv = state.authMode == AuthSessionMode.PAIRED_TV && (!activeSyncVaultId.isNullOrBlank() || !activePairedSyncToken.isNullOrBlank())
        if (!isGoogle && !isPairedTv) return

        // Always update the consolidated appData / vault bundle with 1.5s debounce
        scheduleCloudAppDataSync()

        if (isGoogle) {
            cloudSyncProfileJobs[profile.id]?.cancel()
            cloudSyncProfileJobs[profile.id] = viewModelScope.launch {
                delay(1_500L)
                cloudSyncRepository.saveProfile(uid, profile)
            }
        }
    }

    private fun replaceProfileStateAndPersist(updatedProfile: ViewingProfile) {
        var snapshot: List<ViewingProfile> = emptyList()
        _uiState.update { state ->
            val next = state.profiles.map { if (it.id == updatedProfile.id) updatedProfile else it }
            snapshot = next
            val nextTheme = if (state.activeProfileId == updatedProfile.id) {
                updatedProfile.themePreferences
            } else {
                state.themePreferences
            }
            state.copy(profiles = next, themePreferences = nextTheme)
        }
        viewModelScope.launch {
            storageRepository.saveProfiles(snapshot)
            if (_uiState.value.activeProfileId == updatedProfile.id) {
                storageRepository.saveThemePreferences(updatedProfile.themePreferences)
            }
        }
        scheduleCloudProfileSync(updatedProfile)
    }

    // Profiles management ("Quem está assistindo?")
    fun openProfilePicker() {
        _uiState.update { it.copy(isProfilePickerVisible = true, isSettingsOpen = false) }
    }

    fun selectProfile(profile: ViewingProfile) {
        _uiState.update {
            it.copy(
                activeProfileId = profile.id,
                themePreferences = profile.themePreferences,
                isProfilePickerVisible = false,
            )
        }
        viewModelScope.launch {
            storageRepository.saveActiveProfileId(profile.id)
            storageRepository.saveThemePreferences(profile.themePreferences)
        }
        scheduleCloudAppDataSync()
    }

    fun createProfile(name: String, avatarId: String, theme: ThemePreferences) {
        val current = _uiState.value.profiles
        if (current.size >= MAX_PROFILES) return
        val newId = "profile_${System.currentTimeMillis()}"
        val newProfile = ViewingProfile(
            id = newId,
            name = name.trim().ifEmpty { "Perfil ${current.size + 1}" }.take(30),
            avatarId = avatarId,
            themePreferences = theme,
        )
        val updated = current + newProfile
        _uiState.update { it.copy(profiles = updated) }
        viewModelScope.launch {
            storageRepository.saveProfiles(updated)
        }
        scheduleCloudProfileSync(newProfile)
    }

    fun updateProfile(updatedProfile: ViewingProfile) {
        replaceProfileStateAndPersist(updatedProfile)
    }

    fun deleteProfile(profileId: String) {
        val current = _uiState.value.profiles
        if (current.size <= 1) return
        val remaining = current.filterNot { it.id == profileId }
        val nextActiveId = if (_uiState.value.activeProfileId == profileId) {
            remaining.first().id
        } else {
            _uiState.value.activeProfileId
        }
        val nextTheme = remaining.firstOrNull { it.id == nextActiveId }?.themePreferences
            ?: _uiState.value.themePreferences
        _uiState.update {
            it.copy(
                profiles = remaining,
                activeProfileId = nextActiveId,
                themePreferences = nextTheme,
            )
        }
        viewModelScope.launch {
            storageRepository.saveProfiles(remaining)
            storageRepository.saveActiveProfileId(nextActiveId)
            storageRepository.saveThemePreferences(nextTheme)
            val uid = _uiState.value.accountUid
            if (uid != null && _uiState.value.authMode == AuthSessionMode.GOOGLE) {
                cloudSyncRepository.deleteProfile(uid, profileId)
                scheduleCloudAppDataSync()
            }
        }
    }

    fun openSettings() {
        refreshStorageBreakdown()
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                cacheClearMessage = null,
                backupStatusMessage = null,
            )
        }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun setCorsProxySettings(enabled: Boolean, prefix: String) {
        val cleanPrefix = prefix.trim()
        apiClient.useCorsProxy = enabled
        apiClient.corsProxyPrefix = cleanPrefix
        _uiState.update { it.copy(useCorsProxy = enabled, corsProxyPrefix = cleanPrefix) }
        viewModelScope.launch {
            storageRepository.saveCorsProxySettings(enabled, cleanPrefix)
        }
        scheduleCloudAppDataSync()
    }

    fun updateTheme(updated: ThemePreferences) {
        _uiState.update { it.copy(themePreferences = updated) }
        viewModelScope.launch {
            storageRepository.saveThemePreferences(updated)
        }
        val active = _uiState.value.activeProfile
        if (active != null) {
            replaceProfileStateAndPersist(active.copy(themePreferences = updated))
        }
    }

    fun setLanguage(language: AppLanguage) {
        if (_uiState.value.language == language) return
        _uiState.update { current ->
            current.copy(
                language = language,
                catalogSections = current.catalogSections.map { sec ->
                    if (sec.key.startsWith("fan_")) {
                        sec
                    } else {
                        sec.copy(
                            displayTitle = StremioApiClient.formatCatalogTitle(
                                rawName = sec.catalog.name,
                                type = sec.catalog.type,
                                language = language,
                            )
                        )
                    }
                },
            )
        }
        viewModelScope.launch {
            storageRepository.saveLanguage(language)
        }
        scheduleCloudAppDataSync()
    }

    // Offline Download Manager actions
    fun downloadStream(meta: MetaItem, episode: VideoEpisode?, stream: ResolvedStream) {
        downloadManager.enqueueDownload(
            meta = meta,
            episode = episode,
            stream = stream,
            wifiOnly = _uiState.value.advancedSettings.wifiOnlyDownloads,
        )
        refreshStorageBreakdown()
    }

    fun pauseDownload(downloadId: String) {
        downloadManager.pauseDownload(downloadId)
    }

    fun resumeDownload(downloadId: String) {
        downloadManager.resumeDownload(downloadId, _uiState.value.advancedSettings.wifiOnlyDownloads)
    }

    fun deleteDownload(downloadId: String) {
        downloadManager.deleteDownload(downloadId)
        refreshStorageBreakdown()
    }

    fun playDownloadedItem(item: DownloadedItem) {
        val stream = item.toResolvedStream()
        val meta = MetaItem(
            id = item.mediaId,
            type = item.mediaType,
            name = item.title,
            poster = item.poster,
            background = item.background,
        )
        val ep = if (item.season != null && item.episode != null) {
            VideoEpisode(
                id = item.episodeId ?: "${item.mediaId}:${item.season}:${item.episode}",
                title = item.episodeTitle ?: item.title,
                season = item.season,
                episode = item.episode,
            )
        } else null
        p2pEngine.stopAndClear()
        val savedSeek = _uiState.value.activeContinueWatching
            .firstOrNull { it.key == ContinueWatchingEntry.buildKey(item.mediaType, item.mediaId, item.season, item.episode) }
            ?.positionMs ?: 0L
        _uiState.update {
            it.copy(
                activePlayerStream = stream,
                activePlayerSubtitle = null,
                activePlayerTitle = item.episodeBadge?.let { b -> "${item.title} • $b (Offline)" }
                    ?: "${item.title} (Offline)",
                activePlayerMeta = meta,
                activePlayerEpisode = ep,
                activePlayerInitialSeekMs = savedSeek,
                isPlayerMinimized = false,
            )
        }
    }

    // Advanced Settings, Storage, Backup JSON & GitHub Updates
    fun updateAdvancedSettings(updated: PlayerAdvancedSettings) {
        val prev = _uiState.value.advancedSettings
        val adultRuleChanged = prev.lockAdultContent != updated.lockAdultContent ||
            prev.isParentalPinEnabled != updated.isParentalPinEnabled
        val shouldHideAdultNow = updated.isParentalPinEnabled &&
            updated.lockAdultContent &&
            !_uiState.value.isParentalUnlockedForSession

        _uiState.update { current ->
            val filteredCatalogs = if (shouldHideAdultNow) {
                current.catalogSections.map { sec ->
                    sec.copy(items = sec.items.filterNot(::isAdultContentMeta))
                }
            } else {
                current.catalogSections
            }
            current.copy(
                advancedSettings = updated,
                catalogSections = filteredCatalogs,
            )
        }
        viewModelScope.launch {
            storageRepository.saveAdvancedSettings(updated)
        }
        scheduleCloudAppDataSync()
        if (adultRuleChanged && !shouldHideAdultNow) {
            loadCatalogsForCurrentState(preserveExisting = true)
        }
    }

    fun refreshStorageBreakdown() {
        viewModelScope.launch {
            val breakdown = storageRepository.computeStorageBreakdown()
            _uiState.update { it.copy(storageBreakdown = breakdown) }
        }
    }

    fun clearTemporaryCache() {
        viewModelScope.launch {
            val freed = storageRepository.clearTemporaryCache { apiClient.clearCaches() }
            val updated = storageRepository.computeStorageBreakdown()
            val freedMb = String.format(java.util.Locale.US, "%.1f MB", freed / (1024.0 * 1024.0))
            _uiState.update {
                it.copy(
                    storageBreakdown = updated,
                    cacheClearMessage = "Cache limpo com sucesso ($freedMb liberados). Downloads e perfis preservados.",
                )
            }
        }
    }

    fun exportBackupJson(): String {
        val s = _uiState.value
        val json = storageRepository.exportBackupJson(
            addons = s.addons,
            language = s.language,
            useCorsProxy = s.useCorsProxy,
            corsProxyPrefix = s.corsProxyPrefix,
            profiles = s.profiles,
            activeProfileId = s.activeProfileId,
            advancedSettings = s.advancedSettings,
        )
        _uiState.update { it.copy(backupStatusMessage = "Backup JSON gerado (${s.addons.size} addons, ${s.profiles.size} perfis) ✓") }
        return json
    }

    fun importBackupJson(rawJson: String) {
        val parsed = storageRepository.parseBackupJson(rawJson)
        parsed.fold(
            onSuccess = { data ->
                val targetLang = when (data.language) {
                    com.example.data.model.AppLanguageLike.EN -> AppLanguage.EN
                    com.example.data.model.AppLanguageLike.ES -> AppLanguage.ES
                    else -> AppLanguage.PT_BR
                }
                val finalProfiles = data.profiles.ifEmpty { _uiState.value.profiles }
                val finalActiveProfileId = data.activeProfileId
                    ?.takeIf { id -> finalProfiles.any { it.id == id } }
                    ?: finalProfiles.first().id
                val finalTheme = finalProfiles.firstOrNull { it.id == finalActiveProfileId }?.themePreferences
                    ?: _uiState.value.themePreferences

                apiClient.useCorsProxy = data.useCorsProxy
                apiClient.corsProxyPrefix = data.corsProxyPrefix

                _uiState.update {
                    it.copy(
                        addons = data.addons.ifEmpty { it.addons },
                        language = targetLang,
                        useCorsProxy = data.useCorsProxy,
                        corsProxyPrefix = data.corsProxyPrefix,
                        profiles = finalProfiles,
                        activeProfileId = finalActiveProfileId,
                        themePreferences = finalTheme,
                        advancedSettings = data.advancedSettings,
                        backupStatusMessage = "Backup restaurado (${data.addons.size} addons, ${finalProfiles.size} perfis) ✓",
                    )
                }
                viewModelScope.launch {
                    if (data.addons.isNotEmpty()) storageRepository.saveAddons(data.addons)
                    storageRepository.saveLanguage(targetLang)
                    storageRepository.saveCorsProxySettings(data.useCorsProxy, data.corsProxyPrefix)
                    storageRepository.saveProfiles(finalProfiles)
                    storageRepository.saveActiveProfileId(finalActiveProfileId)
                    storageRepository.saveThemePreferences(finalTheme)
                    storageRepository.saveAdvancedSettings(data.advancedSettings)
                }
                loadCatalogsForCurrentState(preserveExisting = true)
                scheduleCloudAppDataSync()
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(backupStatusMessage = "Arquivo de backup inválido: ${err.message}")
                }
            },
        )
    }

    fun updateGitHubUpdateUrl(rawUrl: String) {
        _uiState.update { it.copy(githubRepoSlug = rawUrl) }
        viewModelScope.launch {
            storageRepository.saveGitHubRepoSlug(rawUrl)
        }
    }

    fun checkGitHubUpdates(repoUrlOrSlug: String, silent: Boolean = false) {
        val clean = repoUrlOrSlug.trim().ifEmpty { DEFAULT_GITHUB_VERSION_JSON_URL }
        viewModelScope.launch {
            if (!silent) {
                storageRepository.saveGitHubRepoSlug(clean)
                _uiState.update {
                    it.copy(
                        githubRepoSlug = clean,
                        githubUpdateState = GitHubUpdateState.Checking,
                        showGitHubUpdateModal = false,
                    )
                }
            }
            val result = apiClient.checkGitHubUpdate(
                repoUrlOrSlug = clean,
                currentVersionName = BuildConfig.VERSION_NAME,
            )
            _uiState.update { current ->
                if (silent && result !is GitHubUpdateState.UpdateAvailable) {
                    current
                } else {
                    current.copy(
                        githubUpdateState = result,
                        showGitHubUpdateModal = !silent && result is GitHubUpdateState.UpdateAvailable,
                    )
                }
            }
        }
    }

    fun openGitHubUpdateModal() {
        if (_uiState.value.githubUpdateState is GitHubUpdateState.UpdateAvailable) {
            _uiState.update { it.copy(showGitHubUpdateModal = true) }
        }
    }

    fun dismissGitHubUpdateModal() {
        _uiState.update { it.copy(showGitHubUpdateModal = false) }
    }
}
