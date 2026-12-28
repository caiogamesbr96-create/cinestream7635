package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AddonManifest
import com.example.data.model.AppLanguageLike
import com.example.data.model.CINEMETA_MANIFEST_URL
import com.example.data.model.CatalogDescriptor
import com.example.data.model.ContinueWatchingEntry
import com.example.data.model.DEFAULT_GITHUB_VERSION_JSON_URL
import com.example.data.model.DeviceInterfaceMode
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedItem
import com.example.data.model.ExternalPlayerOption
import com.example.data.model.ExtraDescriptor
import com.example.data.model.FavoriteItem
import com.example.data.model.InstalledAddon
import com.example.data.model.FENIX_FLIX_MANIFEST_URL
import com.example.data.model.KING_CINE_MANIFEST_URL
import com.example.data.model.KYDRA_WEB_MANIFEST_URL
import com.example.data.model.LEGACY_KING_CINE_MANIFEST_URLS
import com.example.data.model.MAX_CONTINUE_WATCHING
import com.example.data.model.MAX_FAVORITES
import com.example.data.model.MAX_PROFILES
import com.example.data.model.OPENSUBTITLES_MANIFEST_URL
import com.example.data.model.PairedTvAccount
import com.example.data.model.ParsedBackupData
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.ResourceDescriptor
import com.example.data.model.StorageBreakdown
import com.example.data.model.SubtitleBgPref
import com.example.data.model.SubtitleColorPref
import com.example.data.model.SubtitleSizePref
import com.example.data.model.ThemePreferences
import com.example.data.model.TvUiZoomLevel
import com.example.data.model.VideoQualityPref
import com.example.data.model.ViewingProfile
import com.example.data.model.isFenixFlixAddon
import com.example.data.model.isKingCineAddon
import com.example.data.model.isKydraWebAddon
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.addonDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cinestream_addons_prefs"
)

class AddonStorageRepository(private val context: Context) {

    private val addonsJsonKey = stringPreferencesKey("installed_addons_json_v1")
    private val preferredP2pPlayerKey = stringPreferencesKey("preferred_p2p_player_v1")
    private val defaultsV2SeededKey = booleanPreferencesKey("defaults_v2_opensubtitles_seeded")
    private val defaultsV5BothBrAddonsSeededKey = booleanPreferencesKey("defaults_v5_fenix_and_kingcine_seeded")
    private val defaultsV6BrWithKydraSeededKey = booleanPreferencesKey("defaults_v6_br_kydra_and_fixed_kingcine_seeded")
    private val useCorsProxyKey = booleanPreferencesKey("use_cors_proxy_v1")
    private val corsProxyPrefixKey = stringPreferencesKey("cors_proxy_prefix_v1")
    private val isDarkModeKey = booleanPreferencesKey("theme_is_dark_v1")
    private val accentColorKey = stringPreferencesKey("theme_accent_argb_v1")
    private val bgColorKey = stringPreferencesKey("theme_bg_argb_v1")
    private val languageCodeKey = stringPreferencesKey("app_language_code_v1")
    private val profilesJsonKey = stringPreferencesKey("viewing_profiles_json_v1")
    private val activeProfileIdKey = stringPreferencesKey("active_profile_id_v1")
    private val advancedSettingsKey = stringPreferencesKey("advanced_settings_json_v1")
    private val downloadsJsonKey = stringPreferencesKey("offline_downloads_json_v1")
    private val githubRepoSlugKey = stringPreferencesKey("github_repo_slug_v1")
    private val pairedTvAccountKey = stringPreferencesKey("paired_tv_account_json_v1")

    suspend fun loadThemePreferences(): ThemePreferences {
        val prefs = context.addonDataStore.data.first()
        val isDark = prefs[isDarkModeKey] ?: true
        val accent = prefs[accentColorKey]?.toLongOrNull() ?: ThemePreferences.DEFAULT_DARK_ACCENT
        val defaultBg = if (isDark) ThemePreferences.DEFAULT_DARK_BG else ThemePreferences.DEFAULT_LIGHT_BG
        val bg = prefs[bgColorKey]?.toLongOrNull() ?: defaultBg
        return ThemePreferences(
            isDarkMode = isDark,
            accentColorArgb = accent,
            backgroundColorArgb = bg,
        )
    }

    suspend fun saveThemePreferences(theme: ThemePreferences) {
        context.addonDataStore.edit { prefs ->
            prefs[isDarkModeKey] = theme.isDarkMode
            prefs[accentColorKey] = theme.accentColorArgb.toString()
            prefs[bgColorKey] = theme.backgroundColorArgb.toString()
        }
    }

    suspend fun loadLanguage(): AppLanguage {
        val prefs = context.addonDataStore.data.first()
        return AppLanguage.fromCode(prefs[languageCodeKey])
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.addonDataStore.edit { prefs ->
            prefs[languageCodeKey] = language.code
        }
    }

    suspend fun loadPreferredP2pPlayer(): ExternalPlayerOption {
        val prefs = context.addonDataStore.data.first()
        return ExternalPlayerOption.fromId(prefs[preferredP2pPlayerKey])
    }

    suspend fun savePreferredP2pPlayer(option: ExternalPlayerOption) {
        context.addonDataStore.edit { prefs ->
            prefs[preferredP2pPlayerKey] = option.id
        }
    }

    suspend fun loadCorsProxySettings(): Pair<Boolean, String> {
        val prefs = context.addonDataStore.data.first()
        val enabled = prefs[useCorsProxyKey] ?: false
        val rawPrefix = prefs[corsProxyPrefixKey]?.trim().orEmpty()
        return enabled to rawPrefix
    }

    suspend fun saveCorsProxySettings(enabled: Boolean, prefix: String) {
        context.addonDataStore.edit { prefs ->
            prefs[useCorsProxyKey] = enabled
            prefs[corsProxyPrefixKey] = prefix.trim()
        }
    }

    suspend fun loadAddons(): List<InstalledAddon> {
        val prefs = context.addonDataStore.data.first()
        val raw = prefs[addonsJsonKey]
        val v2Seeded = prefs[defaultsV2SeededKey] ?: false
        val v5Seeded = prefs[defaultsV5BothBrAddonsSeededKey] ?: false
        val v6Seeded = prefs[defaultsV6BrWithKydraSeededKey] ?: false

        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                defaultFenixFlixAddon(),
                defaultKingCineAddon(),
                defaultKydraWebAddon(),
                defaultCinemetaAddon(),
                defaultOpenSubtitlesAddon(),
            )
            val serialized = serializeAddons(defaults)
            context.addonDataStore.edit { editPrefs ->
                editPrefs[addonsJsonKey] = serialized
                editPrefs[defaultsV2SeededKey] = true
                editPrefs[defaultsV5BothBrAddonsSeededKey] = true
                editPrefs[defaultsV6BrWithKydraSeededKey] = true
            }
            return defaults
        }

        var wasCorrupted = false
        val parsed = runCatching { deserializeAddons(raw) }
            .getOrElse {
                wasCorrupted = true
                listOf(
                    defaultFenixFlixAddon(),
                    defaultKingCineAddon(),
                    defaultKydraWebAddon(),
                    defaultCinemetaAddon(),
                    defaultOpenSubtitlesAddon(),
                )
            }
            .toMutableList()

        var needsSave = wasCorrupted
        // Migrate broken legacy King Cine URL (kingcine.stremio.net) to live server
        for (idx in parsed.indices) {
            val current = parsed[idx]
            if (LEGACY_KING_CINE_MANIFEST_URLS.any { it.equals(current.manifestUrl, ignoreCase = true) }) {
                parsed[idx] = defaultKingCineAddon().copy(isEnabled = current.isEnabled)
                needsSave = true
            }
        }
        if (!v2Seeded && parsed.none { it.manifestUrl.equals(OPENSUBTITLES_MANIFEST_URL, ignoreCase = true) }) {
            parsed.add(defaultOpenSubtitlesAddon())
            needsSave = true
        }
        if (!v5Seeded || !v6Seeded) {
            if (parsed.none { isKydraWebAddon(it) }) {
                val insertAt = parsed.indexOfLast { isFenixFlixAddon(it) || isKingCineAddon(it) }
                    .let { if (it >= 0) it + 1 else 0 }
                parsed.add(insertAt, defaultKydraWebAddon())
                needsSave = true
            }
            if (parsed.none { isKingCineAddon(it) }) {
                parsed.add(0, defaultKingCineAddon())
                needsSave = true
            }
            if (parsed.none { isFenixFlixAddon(it) }) {
                parsed.add(0, defaultFenixFlixAddon())
                needsSave = true
            }
        }

        if (needsSave || !v2Seeded || !v5Seeded || !v6Seeded) {
            val serialized = if (needsSave) serializeAddons(parsed) else null
            context.addonDataStore.edit { editPrefs ->
                if (serialized != null) editPrefs[addonsJsonKey] = serialized
                editPrefs[defaultsV2SeededKey] = true
                editPrefs[defaultsV5BothBrAddonsSeededKey] = true
                editPrefs[defaultsV6BrWithKydraSeededKey] = true
            }
        }

        return parsed
    }

    suspend fun saveAddons(addons: List<InstalledAddon>) {
        val serialized = serializeAddons(addons)
        context.addonDataStore.edit { prefs ->
            prefs[addonsJsonKey] = serialized
            prefs[defaultsV2SeededKey] = true
            prefs[defaultsV5BothBrAddonsSeededKey] = true
            prefs[defaultsV6BrWithKydraSeededKey] = true
        }
    }

    suspend fun loadProfiles(fallbackTheme: ThemePreferences): List<ViewingProfile> {
        val prefs = context.addonDataStore.data.first()
        val raw = prefs[profilesJsonKey]
        if (raw.isNullOrBlank()) {
            return listOf(ViewingProfile.createDefault().copy(themePreferences = fallbackTheme))
        }
        val parsed = runCatching { deserializeProfiles(raw) }.getOrDefault(emptyList())
        return if (parsed.isEmpty()) {
            listOf(ViewingProfile.createDefault().copy(themePreferences = fallbackTheme))
        } else {
            parsed.take(MAX_PROFILES)
        }
    }

    suspend fun saveProfiles(profiles: List<ViewingProfile>) {
        val serialized = serializeProfiles(profiles.take(MAX_PROFILES))
        context.addonDataStore.edit { prefs ->
            prefs[profilesJsonKey] = serialized
        }
    }

    suspend fun loadActiveProfileId(): String? {
        val prefs = context.addonDataStore.data.first()
        return prefs[activeProfileIdKey]?.takeIf { it.isNotBlank() }
    }

    suspend fun saveActiveProfileId(profileId: String) {
        context.addonDataStore.edit { prefs ->
            prefs[activeProfileIdKey] = profileId
        }
    }

    suspend fun loadAdvancedSettings(): PlayerAdvancedSettings {
        val prefs = context.addonDataStore.data.first()
        val raw = prefs[advancedSettingsKey] ?: return PlayerAdvancedSettings()
        return runCatching { deserializeAdvancedSettings(JSONObject(raw)) }
            .getOrDefault(PlayerAdvancedSettings())
    }

    suspend fun saveAdvancedSettings(settings: PlayerAdvancedSettings) {
        val raw = serializeAdvancedSettings(settings).toString()
        context.addonDataStore.edit { prefs ->
            prefs[advancedSettingsKey] = raw
        }
    }

    suspend fun loadDownloads(): List<DownloadedItem> {
        val prefs = context.addonDataStore.data.first()
        val raw = prefs[downloadsJsonKey] ?: return emptyList()
        return runCatching { deserializeDownloads(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveDownloads(items: List<DownloadedItem>) {
        val raw = serializeDownloads(items)
        context.addonDataStore.edit { prefs ->
            prefs[downloadsJsonKey] = raw
        }
    }

    suspend fun loadGitHubRepoSlug(): String {
        val prefs = context.addonDataStore.data.first()
        val saved = prefs[githubRepoSlugKey]?.trim().orEmpty()
        if (saved.isBlank() || saved.equals("Stremio/stremio-android-tv", ignoreCase = true)) {
            return DEFAULT_GITHUB_VERSION_JSON_URL
        }
        return saved
    }

    suspend fun saveGitHubRepoSlug(slug: String) {
        context.addonDataStore.edit { prefs ->
            prefs[githubRepoSlugKey] = slug.trim()
        }
    }

    suspend fun loadPairedTvAccount(): PairedTvAccount? {
        val prefs = context.addonDataStore.data.first()
        val raw = prefs[pairedTvAccountKey]?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val uid = obj.optString("uid").trim().ifEmpty { return@runCatching null }
            PairedTvAccount(
                uid = uid,
                email = obj.optString("email").trim().takeIf { it.isNotBlank() && it != "null" },
                displayName = obj.optString("displayName").trim().takeIf { it.isNotBlank() && it != "null" },
                photoUrl = obj.optString("photoUrl").trim().takeIf { it.isNotBlank() && it != "null" },
                syncToken = obj.optString("syncToken").trim().takeIf { it.isNotBlank() && it != "null" },
                syncId = obj.optString("syncId").trim().takeIf { it.isNotBlank() && it != "null" },
            )
        }.getOrNull()
    }

    suspend fun savePairedTvAccount(account: PairedTvAccount) {
        val json = JSONObject()
            .put("uid", account.uid)
            .put("email", account.email ?: "")
            .put("displayName", account.displayName ?: "")
            .put("photoUrl", account.photoUrl ?: "")
            .put("syncToken", account.syncToken ?: "")
            .put("syncId", account.syncId ?: "")
            .toString()
        context.addonDataStore.edit { prefs ->
            prefs[pairedTvAccountKey] = json
        }
    }

    suspend fun clearPairedTvAccount() {
        context.addonDataStore.edit { prefs ->
            prefs.remove(pairedTvAccountKey)
        }
    }

    fun offlineDownloadsRoot(): File {
        val dir = File(context.filesDir, "offline_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun computeStorageBreakdown(): StorageBreakdown = withContext(Dispatchers.IO) {
        val cacheBytes = dirSizeBytes(File(context.cacheDir, "stremio_http_cache")) +
            dirSizeBytes(File(context.cacheDir, "image_cache")) +
            dirSizeBytes(File(context.cacheDir, "p2p_buffer")) +
            dirSizeBytes(File(context.cacheDir, "torrent_stream"))
        val downloadsBytes = dirSizeBytes(offlineDownloadsRoot())
        StorageBreakdown(
            cacheBytes = cacheBytes,
            offlineDownloadsBytes = downloadsBytes,
        )
    }

    suspend fun clearTemporaryCache(onClearHttpCache: () -> Unit): Long = withContext(Dispatchers.IO) {
        val before = computeStorageBreakdown().cacheBytes
        onClearHttpCache()
        listOf("stremio_http_cache", "image_cache", "p2p_buffer", "torrent_stream").forEach { sub ->
            val target = File(context.cacheDir, sub)
            if (target.exists()) {
                target.deleteRecursively()
            }
        }
        before
    }

    fun exportBackupJson(
        addons: List<InstalledAddon>,
        language: AppLanguage,
        useCorsProxy: Boolean,
        corsProxyPrefix: String,
        profiles: List<ViewingProfile>,
        activeProfileId: String,
        advancedSettings: PlayerAdvancedSettings,
    ): String {
        return JSONObject()
            .put("schema", "cinestream_backup_v1")
            .put("exportedAtMs", System.currentTimeMillis())
            .put("languageCode", language.code)
            .put("useCorsProxy", useCorsProxy)
            .put("corsProxyPrefix", corsProxyPrefix)
            .put("activeProfileId", activeProfileId)
            .put("addons", JSONArray(serializeAddons(addons)))
            .put("profiles", JSONArray(serializeProfiles(profiles)))
            .put("advancedSettings", serializeAdvancedSettings(advancedSettings))
            .toString(2)
    }

    fun parseBackupJson(raw: String): Result<ParsedBackupData> = runCatching {
        val obj = JSONObject(raw)
        val addonsArr = obj.optJSONArray("addons") ?: JSONArray()
        val parsedAddons = deserializeAddons(addonsArr.toString())
        val profilesArr = obj.optJSONArray("profiles") ?: JSONArray()
        val parsedProfiles = deserializeProfiles(profilesArr.toString())
        val settingsObj = obj.optJSONObject("advancedSettings")
        val parsedSettings = if (settingsObj != null) {
            deserializeAdvancedSettings(settingsObj)
        } else {
            PlayerAdvancedSettings()
        }
        ParsedBackupData(
            addons = parsedAddons,
            language = AppLanguageLike.fromCode(obj.optString("languageCode")),
            useCorsProxy = obj.optBoolean("useCorsProxy", false),
            corsProxyPrefix = obj.optString("corsProxyPrefix").trim(),
            profiles = parsedProfiles,
            activeProfileId = obj.optString("activeProfileId").takeIf { it.isNotBlank() },
            advancedSettings = parsedSettings,
        )
    }

    private fun dirSizeBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
    }

    private fun serializeAdvancedSettings(s: PlayerAdvancedSettings): JSONObject =
        JSONObject()
            .put("autoPlayNextEpisode", s.autoPlayNextEpisode)
            .put("showSkipIntroButton", s.showSkipIntroButton)
            .put("preferredQuality", s.preferredQuality.name)
            .put("keepScreenOn", s.keepScreenOn)
            .put("subtitleSize", s.subtitleSize.name)
            .put("subtitleColor", s.subtitleColor.name)
            .put("subtitleBackground", s.subtitleBackground.name)
            .put("wifiOnlyDownloads", s.wifiOnlyDownloads)
            .put("dataSaverMode", s.dataSaverMode)
            .put("parentalPin", s.parentalPin ?: "")
            .put("lockAdultContent", s.lockAdultContent)
            .put("lockAddonManager", s.lockAddonManager)
            .put("interfaceMode", s.interfaceMode.name)
            .put("tvUiZoom", s.tvUiZoom.name)
            .apply {
                if (s.tvLowRamLiteMode != null) {
                    put("tvLowRamLiteMode", s.tvLowRamLiteMode)
                } else {
                    remove("tvLowRamLiteMode")
                }
            }

    private fun deserializeAdvancedSettings(obj: JSONObject): PlayerAdvancedSettings =
        PlayerAdvancedSettings(
            autoPlayNextEpisode = obj.optBoolean("autoPlayNextEpisode", true),
            showSkipIntroButton = obj.optBoolean("showSkipIntroButton", true),
            preferredQuality = VideoQualityPref.fromName(obj.optString("preferredQuality")),
            keepScreenOn = obj.optBoolean("keepScreenOn", true),
            subtitleSize = SubtitleSizePref.fromName(obj.optString("subtitleSize")),
            subtitleColor = SubtitleColorPref.fromName(obj.optString("subtitleColor")),
            subtitleBackground = SubtitleBgPref.fromName(obj.optString("subtitleBackground")),
            wifiOnlyDownloads = obj.optBoolean("wifiOnlyDownloads", true),
            dataSaverMode = obj.optBoolean("dataSaverMode", false),
            parentalPin = obj.optString("parentalPin").trim().takeIf { it.length == 4 },
            lockAdultContent = obj.optBoolean("lockAdultContent", false),
            lockAddonManager = obj.optBoolean("lockAddonManager", false),
            interfaceMode = DeviceInterfaceMode.fromName(obj.optString("interfaceMode")),
            tvUiZoom = TvUiZoomLevel.fromName(obj.optString("tvUiZoom")),
            tvLowRamLiteMode = if (obj.has("tvLowRamLiteMode") && !obj.isNull("tvLowRamLiteMode")) {
                obj.optBoolean("tvLowRamLiteMode")
            } else {
                null
            },
        )

    private fun serializeDownloads(items: List<DownloadedItem>): String {
        val arr = JSONArray()
        for (d in items) {
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("mediaId", d.mediaId)
                    .put("mediaType", d.mediaType)
                    .put("title", d.title)
                    .put("poster", d.poster ?: "")
                    .put("background", d.background ?: "")
                    .put("episodeId", d.episodeId ?: "")
                    .put("season", d.season ?: JSONObject.NULL)
                    .put("episode", d.episode ?: JSONObject.NULL)
                    .put("episodeTitle", d.episodeTitle ?: "")
                    .put("streamAddonName", d.streamAddonName)
                    .put("qualityLabel", d.qualityLabel)
                    .put("localFilePath", d.localFilePath)
                    .put("sourceUrl", d.sourceUrl ?: "")
                    .put("magnetUri", d.magnetUri ?: "")
                    .put("infoHash", d.infoHash ?: "")
                    .put("fileIdx", d.fileIdx ?: JSONObject.NULL)
                    .put("isHls", d.isHls)
                    .put("downloadedBytes", d.downloadedBytes)
                    .put("totalBytes", d.totalBytes)
                    .put("status", d.status.name)
                    .put("errorMessage", d.errorMessage ?: "")
                    .put("createdAtMs", d.createdAtMs)
            )
        }
        return arr.toString()
    }

    private fun deserializeDownloads(raw: String): List<DownloadedItem> {
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { continue }
                val localPath = obj.optString("localFilePath").trim().ifEmpty { continue }
                val parsedStatus = runCatching {
                    DownloadStatus.valueOf(obj.optString("status"))
                }.getOrDefault(DownloadStatus.FAILED)
                val normalizedStatus = if (parsedStatus == DownloadStatus.DOWNLOADING || parsedStatus == DownloadStatus.QUEUED) {
                    DownloadStatus.PAUSED
                } else parsedStatus
                add(
                    DownloadedItem(
                        id = id,
                        mediaId = obj.optString("mediaId"),
                        mediaType = obj.optString("mediaType"),
                        title = obj.optString("title"),
                        poster = obj.optString("poster").takeIf { it.isNotBlank() && it != "null" },
                        background = obj.optString("background").takeIf { it.isNotBlank() && it != "null" },
                        episodeId = obj.optString("episodeId").takeIf { it.isNotBlank() && it != "null" },
                        season = if (obj.isNull("season")) null else obj.optInt("season"),
                        episode = if (obj.isNull("episode")) null else obj.optInt("episode"),
                        episodeTitle = obj.optString("episodeTitle").takeIf { it.isNotBlank() && it != "null" },
                        streamAddonName = obj.optString("streamAddonName"),
                        qualityLabel = obj.optString("qualityLabel"),
                        localFilePath = localPath,
                        sourceUrl = obj.optString("sourceUrl").takeIf { it.isNotBlank() && it != "null" },
                        magnetUri = obj.optString("magnetUri").takeIf { it.isNotBlank() && it != "null" },
                        infoHash = obj.optString("infoHash").takeIf { it.isNotBlank() && it != "null" },
                        fileIdx = if (obj.isNull("fileIdx")) null else obj.optInt("fileIdx"),
                        isHls = obj.optBoolean("isHls", false),
                        downloadedBytes = obj.optLong("downloadedBytes", 0L),
                        totalBytes = obj.optLong("totalBytes", 0L),
                        status = normalizedStatus,
                        errorMessage = obj.optString("errorMessage").takeIf { it.isNotBlank() && it != "null" },
                        createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                    )
                )
            }
        }
    }

    fun defaultFenixFlixAddon(): InstalledAddon = InstalledAddon(
        manifestUrl = FENIX_FLIX_MANIFEST_URL,
        baseUrl = FENIX_FLIX_MANIFEST_URL.removeSuffix("/manifest.json"),
        isEnabled = true,
        isDefault = true,
        manifest = AddonManifest(
            id = "com.fenixflix",
            name = "FenixFlix",
            version = "1.3.3",
            description = "Addon brasileiro para filmes, séries, doramas e animes dublados e legendados em Português.",
            logo = "https://files.catbox.moe/mtoh35.png",
            types = listOf("movie", "series", "anime"),
            resources = listOf(
                ResourceDescriptor("stream"),
                ResourceDescriptor("catalog"),
                ResourceDescriptor(
                    name = "meta",
                    types = listOf("movie", "series", "anime"),
                    idPrefixes = listOf("tt", "tmdb", "dramabox", "zeusanime2", "zeusanimev2", "zeusanime"),
                ),
            ),
            catalogs = listOf(
                CatalogDescriptor(type = "movie", id = "populares_fenix", name = "Populares"),
                CatalogDescriptor(type = "series", id = "populares_fenix", name = "Populares"),
                CatalogDescriptor(type = "movie", id = "recentes_servidor", name = "Adicionados"),
                CatalogDescriptor(type = "series", id = "recentes_servidor", name = "Adicionados"),
                CatalogDescriptor(
                    type = "movie",
                    id = "busca_fenix",
                    name = "Busca FenixFlix",
                    extra = listOf(ExtraDescriptor("search", isRequired = true)),
                ),
                CatalogDescriptor(
                    type = "series",
                    id = "busca_fenix",
                    name = "Busca FenixFlix",
                    extra = listOf(ExtraDescriptor("search", isRequired = true)),
                ),
            ),
            idPrefixes = listOf("tt", "tmdb", "dramabox", "kitsu", "mal", "anilist", "anidb", "zeusanime2", "zeusanimev2", "zeusanime"),
        ),
    )

    fun defaultKingCineAddon(): InstalledAddon = InstalledAddon(
        manifestUrl = KING_CINE_MANIFEST_URL,
        baseUrl = KING_CINE_MANIFEST_URL.removeSuffix("/manifest.json"),
        isEnabled = true,
        isDefault = true,
        manifest = AddonManifest(
            id = "org.ivadz.kingcine",
            name = "King Cine",
            version = "0.9.119",
            description = "Addon brasileiro pré-vinculado para filmes, séries, TV ao vivo e legendas em Português.",
            logo = "https://79-182-27-188.sslip.io/logo.jpg",
            types = listOf("movie", "series", "tv"),
            resources = listOf(
                ResourceDescriptor("catalog", types = listOf("tv"), idPrefixes = listOf("kc-tv:")),
                ResourceDescriptor("meta", types = listOf("tv"), idPrefixes = listOf("kc-tv:")),
                ResourceDescriptor("stream", types = listOf("movie", "series", "tv"), idPrefixes = listOf("tt", "kc-tv:")),
                ResourceDescriptor("subtitles", types = listOf("movie", "series"), idPrefixes = listOf("tt")),
            ),
            catalogs = listOf(
                CatalogDescriptor(type = "tv", id = "kingcine-tv-destaques", name = "Destaques TV"),
                CatalogDescriptor(type = "tv", id = "kingcine-tv-aberta", name = "TV Aberta"),
            ),
            idPrefixes = listOf("tt", "kc-tv:"),
        ),
    )

    fun defaultKydraWebAddon(): InstalledAddon = InstalledAddon(
        manifestUrl = KYDRA_WEB_MANIFEST_URL,
        baseUrl = KYDRA_WEB_MANIFEST_URL.removeSuffix("/manifest.json"),
        isEnabled = true,
        isDefault = true,
        manifest = AddonManifest(
            id = "community.kydra.addon",
            name = "Kydra Web",
            version = "3.1.0",
            description = "Addon brasileiro pré-vinculado para streams e metadados de filmes e séries em Português.",
            logo = "https://kydra-addon.vercel.app/static/img/kydra-logo.png",
            types = listOf("movie", "series"),
            resources = listOf(
                ResourceDescriptor("meta"),
                ResourceDescriptor("stream"),
            ),
            catalogs = emptyList(),
            idPrefixes = listOf("tt", "tmdb:", "atena:", "poseidon:", "kratos:", "zeus:", "joe:"),
        ),
    )

    fun defaultCinemetaAddon(): InstalledAddon = InstalledAddon(
        manifestUrl = CINEMETA_MANIFEST_URL,
        baseUrl = "https://v3-cinemeta.strem.io",
        isEnabled = true,
        isDefault = true,
        manifest = AddonManifest(
            id = "com.linvo.cinemeta",
            name = "Cinemeta",
            version = "3.0.14",
            description = "Addon oficial de metadados e catálogos de filmes e séries do Stremio.",
            types = listOf("movie", "series"),
            resources = listOf(
                ResourceDescriptor("catalog", types = listOf("movie", "series")),
                ResourceDescriptor("meta", types = listOf("movie", "series"), idPrefixes = listOf("tt")),
            ),
            catalogs = listOf(
                CatalogDescriptor(
                    type = "movie",
                    id = "top",
                    name = "Popular",
                    extra = listOf(ExtraDescriptor("search"), ExtraDescriptor("genre")),
                ),
                CatalogDescriptor(
                    type = "series",
                    id = "top",
                    name = "Popular",
                    extra = listOf(ExtraDescriptor("search"), ExtraDescriptor("genre")),
                ),
                CatalogDescriptor(
                    type = "movie",
                    id = "imdbRating",
                    name = "Featured",
                    extra = listOf(ExtraDescriptor("genre")),
                ),
                CatalogDescriptor(
                    type = "series",
                    id = "imdbRating",
                    name = "Featured",
                    extra = listOf(ExtraDescriptor("genre")),
                ),
            ),
            idPrefixes = listOf("tt"),
        ),
    )

    fun defaultOpenSubtitlesAddon(): InstalledAddon = InstalledAddon(
        manifestUrl = OPENSUBTITLES_MANIFEST_URL,
        baseUrl = "https://opensubtitles-v3.strem.io",
        isEnabled = true,
        isDefault = true,
        manifest = AddonManifest(
            id = "org.stremio.opensubtitlesv3",
            name = "OpenSubtitles v3",
            version = "1.0.0",
            description = "Addon oficial de legendas automáticas em Português e outros idiomas.",
            types = listOf("movie", "series"),
            resources = listOf(
                ResourceDescriptor(
                    name = "subtitles",
                    types = listOf("movie", "series"),
                    idPrefixes = listOf("tt"),
                ),
            ),
            catalogs = emptyList(),
            idPrefixes = listOf("tt"),
        ),
    )

    private fun serializeProfiles(profiles: List<ViewingProfile>): String {
        val arr = JSONArray()
        for (p in profiles) {
            val favArr = JSONArray()
            for (f in p.favorites.take(MAX_FAVORITES)) {
                favArr.put(
                    JSONObject()
                        .put("id", f.id)
                        .put("type", f.type)
                        .put("name", f.name)
                        .put("poster", f.poster ?: "")
                        .put("background", f.background ?: "")
                        .put("releaseInfo", f.releaseInfo ?: "")
                        .put("imdbRating", f.imdbRating ?: "")
                )
            }
            val cwArr = JSONArray()
            for (c in p.continueWatching.take(MAX_CONTINUE_WATCHING)) {
                cwArr.put(
                    JSONObject()
                        .put("key", c.key)
                        .put("mediaId", c.mediaId)
                        .put("mediaType", c.mediaType)
                        .put("title", c.title)
                        .put("poster", c.poster ?: "")
                        .put("background", c.background ?: "")
                        .put("episodeId", c.episodeId ?: "")
                        .put("season", c.season ?: JSONObject.NULL)
                        .put("episode", c.episode ?: JSONObject.NULL)
                        .put("episodeTitle", c.episodeTitle ?: "")
                        .put("positionMs", c.positionMs)
                        .put("durationMs", c.durationMs)
                        .put("streamUrl", c.streamUrl ?: "")
                        .put("streamInfoHash", c.streamInfoHash ?: "")
                        .put("streamMagnetUri", c.streamMagnetUri ?: "")
                        .put("streamAddonName", c.streamAddonName ?: "")
                        .put("streamName", c.streamName ?: "")
                        .put("streamTitle", c.streamTitle ?: "")
                        .put("updatedAtMs", c.updatedAtMs)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("avatarId", p.avatarId)
                    .put("isDarkMode", p.themePreferences.isDarkMode)
                    .put("accentColorArgb", p.themePreferences.accentColorArgb)
                    .put("backgroundColorArgb", p.themePreferences.backgroundColorArgb)
                    .put("favorites", favArr)
                    .put("continueWatching", cwArr)
            )
        }
        return arr.toString()
    }

    private fun deserializeProfiles(raw: String): List<ViewingProfile> {
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifEmpty { continue }
                val name = obj.optString("name").trim().ifEmpty { "Perfil" }
                val avatarId = obj.optString("avatarId").trim().ifEmpty { "movie" }
                val isDark = obj.optBoolean("isDarkMode", true)
                val accent = obj.optLong("accentColorArgb", ThemePreferences.DEFAULT_DARK_ACCENT)
                val defaultBg = if (isDark) ThemePreferences.DEFAULT_DARK_BG else ThemePreferences.DEFAULT_LIGHT_BG
                val bg = obj.optLong("backgroundColorArgb", defaultBg)

                val favArr = obj.optJSONArray("favorites") ?: JSONArray()
                val favorites = buildList {
                    for (j in 0 until favArr.length()) {
                        val f = favArr.optJSONObject(j) ?: continue
                        val fid = f.optString("id").trim().ifEmpty { continue }
                        val ftype = f.optString("type").trim().ifEmpty { continue }
                        val fname = f.optString("name").trim().ifEmpty { continue }
                        add(
                            FavoriteItem(
                                id = fid,
                                type = ftype,
                                name = fname,
                                poster = f.optString("poster").takeIf { it.isNotBlank() && it != "null" },
                                background = f.optString("background").takeIf { it.isNotBlank() && it != "null" },
                                releaseInfo = f.optString("releaseInfo").takeIf { it.isNotBlank() && it != "null" },
                                imdbRating = f.optString("imdbRating").takeIf { it.isNotBlank() && it != "null" },
                            )
                        )
                    }
                }

                val cwArr = obj.optJSONArray("continueWatching") ?: JSONArray()
                val continueWatching = buildList {
                    for (j in 0 until cwArr.length()) {
                        val c = cwArr.optJSONObject(j) ?: continue
                        val key = c.optString("key").trim().ifEmpty { continue }
                        val mediaId = c.optString("mediaId").trim().ifEmpty { continue }
                        val mediaType = c.optString("mediaType").trim().ifEmpty { continue }
                        val title = c.optString("title").trim().ifEmpty { continue }
                        add(
                            ContinueWatchingEntry(
                                key = key,
                                mediaId = mediaId,
                                mediaType = mediaType,
                                title = title,
                                poster = c.optString("poster").takeIf { it.isNotBlank() && it != "null" },
                                background = c.optString("background").takeIf { it.isNotBlank() && it != "null" },
                                episodeId = c.optString("episodeId").takeIf { it.isNotBlank() && it != "null" },
                                season = if (c.isNull("season")) null else c.optInt("season"),
                                episode = if (c.isNull("episode")) null else c.optInt("episode"),
                                episodeTitle = c.optString("episodeTitle").takeIf { it.isNotBlank() && it != "null" },
                                positionMs = c.optLong("positionMs", 0L),
                                durationMs = c.optLong("durationMs", 0L),
                                streamUrl = c.optString("streamUrl").takeIf { it.isNotBlank() && it != "null" },
                                streamInfoHash = c.optString("streamInfoHash").takeIf { it.isNotBlank() && it != "null" },
                                streamMagnetUri = c.optString("streamMagnetUri").takeIf { it.isNotBlank() && it != "null" },
                                streamAddonName = c.optString("streamAddonName").takeIf { it.isNotBlank() && it != "null" },
                                streamName = c.optString("streamName").takeIf { it.isNotBlank() && it != "null" },
                                streamTitle = c.optString("streamTitle").takeIf { it.isNotBlank() && it != "null" },
                                updatedAtMs = c.optLong("updatedAtMs", 0L),
                            )
                        )
                    }
                }.sortedByDescending { it.updatedAtMs }

                add(
                    ViewingProfile(
                        id = id,
                        name = name,
                        avatarId = avatarId,
                        themePreferences = ThemePreferences(
                            isDarkMode = isDark,
                            accentColorArgb = accent,
                            backgroundColorArgb = bg,
                        ),
                        favorites = favorites,
                        continueWatching = continueWatching,
                    )
                )
            }
        }
    }

    private fun serializeAddons(addons: List<InstalledAddon>): String {
        val arr = JSONArray()
        for (addon in addons) {
            val obj = JSONObject()
                .put("manifestUrl", addon.manifestUrl)
                .put("baseUrl", addon.baseUrl)
                .put("isEnabled", addon.isEnabled)
                .put("isDefault", addon.isDefault)
                .put("manifest", manifestToJson(addon.manifest))
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun deserializeAddons(raw: String): List<InstalledAddon> {
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val manifestUrl = obj.optString("manifestUrl").trim()
                val baseUrl = obj.optString("baseUrl").trim()
                val manifestObj = obj.optJSONObject("manifest") ?: continue
                if (manifestUrl.isEmpty() || baseUrl.isEmpty()) continue
                val isEnabled = obj.optBoolean("isEnabled", true)
                if (LEGACY_KING_CINE_MANIFEST_URLS.any { it.equals(manifestUrl, ignoreCase = true) }) {
                    add(defaultKingCineAddon().copy(isEnabled = isEnabled))
                } else {
                    add(
                        InstalledAddon(
                            manifestUrl = manifestUrl,
                            baseUrl = baseUrl,
                            isEnabled = isEnabled,
                            isDefault = obj.optBoolean("isDefault", false),
                            manifest = jsonToManifest(manifestObj),
                        )
                    )
                }
            }
        }
    }

    private fun manifestToJson(manifest: AddonManifest): JSONObject {
        val typesArr = JSONArray(manifest.types)
        val prefixesArr = JSONArray(manifest.idPrefixes)

        val resArr = JSONArray()
        for (res in manifest.resources) {
            resArr.put(
                JSONObject()
                    .put("name", res.name)
                    .put("types", JSONArray(res.types))
                    .put("idPrefixes", JSONArray(res.idPrefixes))
            )
        }

        val catArr = JSONArray()
        for (cat in manifest.catalogs) {
            val exArr = JSONArray()
            for (ex in cat.extra) {
                exArr.put(JSONObject().put("name", ex.name).put("isRequired", ex.isRequired))
            }
            catArr.put(
                JSONObject()
                    .put("type", cat.type)
                    .put("id", cat.id)
                    .put("name", cat.name)
                    .put("extra", exArr)
            )
        }

        return JSONObject()
            .put("id", manifest.id)
            .put("name", manifest.name)
            .put("version", manifest.version)
            .put("description", manifest.description)
            .put("logo", manifest.logo ?: "")
            .put("types", typesArr)
            .put("idPrefixes", prefixesArr)
            .put("resources", resArr)
            .put("catalogs", catArr)
    }

    private fun jsonToManifest(obj: JSONObject): AddonManifest {
        val types = obj.optJSONArray("types").toList()
        val prefixes = obj.optJSONArray("idPrefixes").toList()

        val resArr = obj.optJSONArray("resources") ?: JSONArray()
        val resources = buildList {
            for (i in 0 until resArr.length()) {
                val r = resArr.optJSONObject(i) ?: continue
                val resName = r.optString("name").trim()
                if (resName.isEmpty() || resName == "null") continue
                add(
                    ResourceDescriptor(
                        name = resName,
                        types = r.optJSONArray("types").toList(),
                        idPrefixes = r.optJSONArray("idPrefixes").toList(),
                    )
                )
            }
        }

        val catArr = obj.optJSONArray("catalogs") ?: JSONArray()
        val catalogs = buildList {
            for (i in 0 until catArr.length()) {
                val c = catArr.optJSONObject(i) ?: continue
                val catType = c.optString("type").trim()
                val catId = c.optString("id").trim()
                if (catType.isEmpty() || catId.isEmpty()) continue
                val exArr = c.optJSONArray("extra") ?: JSONArray()
                val extras = buildList {
                    for (j in 0 until exArr.length()) {
                        val e = exArr.optJSONObject(j) ?: continue
                        val exName = e.optString("name").trim()
                        if (exName.isEmpty() || exName == "null") continue
                        add(ExtraDescriptor(exName, e.optBoolean("isRequired", false)))
                    }
                }
                add(
                    CatalogDescriptor(
                        type = catType,
                        id = catId,
                        name = c.optString("name").trim().ifEmpty { catId },
                        extra = extras,
                    )
                )
            }
        }

        return AddonManifest(
            id = obj.optString("id").trim(),
            name = obj.optString("name").trim(),
            version = obj.optString("version").trim(),
            description = obj.optString("description").trim().takeUnless { it == "null" }.orEmpty(),
            logo = obj.optString("logo").trim().takeIf {
                it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
            },
            types = types,
            resources = resources,
            catalogs = catalogs,
            idPrefixes = prefixes,
        )
    }

    private fun JSONArray?.toList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val s = optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }
}
