package com.example.data.model

import androidx.compose.runtime.Immutable

const val CINEMETA_MANIFEST_URL = "https://v3-cinemeta.strem.io/manifest.json"
const val OPENSUBTITLES_MANIFEST_URL = "https://opensubtitles-v3.strem.io/manifest.json"
const val FENIX_FLIX_MANIFEST_URL = "https://fenixflix.fenixhub.online/manifest.json"
const val KING_CINE_MANIFEST_URL = "https://79-182-27-188.sslip.io/manifest.json"
const val KYDRA_WEB_MANIFEST_URL = "https://kydra-addon.vercel.app/manifest.json"
val LEGACY_KING_CINE_MANIFEST_URLS = setOf(
    "https://kingcine.stremio.net/manifest.json",
)
const val PUBLIC_DOMAIN_MANIFEST_URL = "https://publicdomainmovies.net/manifest.json"
const val DEFAULT_CORS_PROXY_PREFIX = "https://corsproxy.io/?"
const val APP_VERSION = "1.3.0"
const val DEFAULT_GITHUB_VERSION_JSON_URL = "https://raw.githubusercontent.com/caiogamesbr96-create/cinestream/main/versao.json"
const val DEFAULT_GITHUB_RELEASES_LATEST_URL = "https://github.com/caiogamesbr96-create/cinestream/releases/latest"

fun isFenixFlixAddon(addon: InstalledAddon): Boolean {
    val hay = "${addon.manifest.id} ${addon.manifest.name} ${addon.manifestUrl}".lowercase()
    return hay.contains("fenixflix") ||
        hay.contains("fenix flix") ||
        hay.contains("fenix-flix") ||
        hay.contains("fênix flix") ||
        hay.contains("fenixhub")
}

fun isKingCineAddon(addon: InstalledAddon): Boolean {
    val hay = "${addon.manifest.id} ${addon.manifest.name} ${addon.manifestUrl}".lowercase()
    return hay.contains("kingcine") ||
        hay.contains("king cine") ||
        hay.contains("king-cine") ||
        hay.contains("79-182-27-188.sslip.io")
}

fun isKydraWebAddon(addon: InstalledAddon): Boolean {
    val hay = "${addon.manifest.id} ${addon.manifest.name} ${addon.manifestUrl}".lowercase()
    return hay.contains("kydra")
}

fun isFeaturedBrAddon(addon: InstalledAddon): Boolean =
    isFenixFlixAddon(addon) || isKingCineAddon(addon) || isKydraWebAddon(addon)

data class RecommendedAddon(
    val id: String,
    val name: String,
    val description: String,
    val manifestUrl: String?,
    val badge: String,
    val tags: List<String>,
    val isCustomPrompt: Boolean = false,
)

val RECOMMENDED_OPEN_ADDONS: List<RecommendedAddon> = listOf(
    RecommendedAddon(
        id = "fenix_flix",
        name = "Fênix Flix (PT-BR)",
        description = "Addon comunitário brasileiro para filmes, séries, novelas, doramas e animes dublados e legendados em Português.",
        manifestUrl = FENIX_FLIX_MANIFEST_URL,
        badge = "PT-BR",
        tags = listOf("catalog", "meta", "stream"),
    ),
    RecommendedAddon(
        id = "king_cine",
        name = "King Cine (PT-BR)",
        description = "Addon comunitário brasileiro para filmes, séries e TV ao vivo em Português.",
        manifestUrl = KING_CINE_MANIFEST_URL,
        badge = "PT-BR",
        tags = listOf("catalog", "meta", "stream", "subtitles"),
    ),
    RecommendedAddon(
        id = "kydra_web",
        name = "Kydra Web (PT-BR)",
        description = "Addon comunitário brasileiro para streams de filmes e séries em Português.",
        manifestUrl = KYDRA_WEB_MANIFEST_URL,
        badge = "PT-BR",
        tags = listOf("meta", "stream"),
    ),
    RecommendedAddon(
        id = "cinemeta",
        name = "Cinemeta (Oficial)",
        description = "Catálogos principais de Filmes e Séries, sinopses, elenco e notas IMDb.",
        manifestUrl = CINEMETA_MANIFEST_URL,
        badge = "Oficial",
        tags = listOf("catalog", "meta"),
    ),
    RecommendedAddon(
        id = "opensubtitles_v3",
        name = "OpenSubtitles v3 (Oficial)",
        description = "Legendas automáticas em Português e dezenas de outros idiomas.",
        manifestUrl = OPENSUBTITLES_MANIFEST_URL,
        badge = "Oficial",
        tags = listOf("subtitles"),
    ),
    RecommendedAddon(
        id = "publicdomainmovies",
        name = "Public Domain Movies",
        description = "Filmes clássicos de domínio público com reprodução direta aberta.",
        manifestUrl = PUBLIC_DOMAIN_MANIFEST_URL,
        badge = "Aberto",
        tags = listOf("catalog", "meta", "stream"),
    ),
    RecommendedAddon(
        id = "custom_local_iptv",
        name = "Local Files / IPTV M3U",
        description = "Cole acima o link manifest.json de qualquer addon comunitário externo (IPTV, listas locais ou streams).",
        manifestUrl = null,
        badge = "Comunidade",
        tags = listOf("catalog", "stream"),
        isCustomPrompt = true,
    ),
)

enum class HomeFilter(val label: String, val typeKey: String?) {
    HOME("Início", null),
    MOVIES("Filmes", "movie"),
    SERIES("Séries", "series"),
    ANIMES("Animes", "anime"),
    FAN_MADE("Feitos por Fãs", null),
    DOWNLOADS("Downloads", null),
}

enum class TypeFilterOption(val typeKey: String?) {
    ALL(null),
    MOVIE("movie"),
    SERIES("series"),
    ANIME("anime"),
}

enum class GenreOption(val keywords: List<String>) {
    ALL(emptyList()),
    ACTION(listOf("action", "ação", "acao", "acción", "accion", "adventure")),
    COMEDY(listOf("comedy", "comédia", "comedia")),
    DRAMA(listOf("drama")),
    HORROR(listOf("horror", "terror", "thriller")),
    SCI_FI(listOf("sci-fi", "science fiction", "ficção", "ficcao", "ciencia ficción")),
    ANIME(listOf("anime", "animation", "animação", "animacion", "animación")),
    DOCUMENTARY(listOf("documentary", "documentário", "documentario", "documental")),
}

enum class YearFilterOption {
    ALL,
    Y2026,
    Y2025,
    Y2024,
    Y2023,
    D2020S,
    D2010S,
    D2000S,
    CLASSIC,
}

enum class SortOption {
    DEFAULT,
    NEWEST,
    RATING,
    TITLE_ASC,
}

enum class VideoAspectRatio {
    FIT,
    FILL,
    STRETCH,
    RATIO_16_9,
}

@Immutable
data class AdvancedFilterState(
    val typeFilter: TypeFilterOption = TypeFilterOption.ALL,
    val genre: GenreOption = GenreOption.ALL,
    val year: YearFilterOption = YearFilterOption.ALL,
    val sortBy: SortOption = SortOption.DEFAULT,
    val fanMadeOnly: Boolean = false,
) {
    val activeCount: Int
        get() = listOf(
            typeFilter != TypeFilterOption.ALL,
            genre != GenreOption.ALL,
            year != YearFilterOption.ALL,
            sortBy != SortOption.DEFAULT,
            fanMadeOnly,
        ).count { it }

    fun hasActiveFilters(): Boolean = activeCount > 0

    fun applyTo(items: List<MetaItem>, defaultAddonNames: Set<String>): List<MetaItem> {
        val filtered = items.filter { item ->
            val typeOk = when (typeFilter) {
                TypeFilterOption.ALL -> true
                TypeFilterOption.ANIME -> item.type.equals("anime", ignoreCase = true) ||
                    item.genres.any { g ->
                        g.contains("anime", ignoreCase = true) ||
                            g.contains("animation", ignoreCase = true) ||
                            g.contains("animação", ignoreCase = true)
                    }
                else -> item.type.equals(typeFilter.typeKey, ignoreCase = true)
            }

            val genreOk = if (genre == GenreOption.ALL) {
                true
            } else {
                val haystack = buildString {
                    item.genres.forEach { append(it.lowercase()).append(' ') }
                    item.description?.let { append(it.lowercase()).append(' ') }
                }
                genre.keywords.any { kw -> haystack.contains(kw) }
            }

            val yearOk = if (year == YearFilterOption.ALL) {
                true
            } else {
                val parsedYear = extractYear(item.releaseInfo)
                if (parsedYear == null) {
                    false
                } else {
                    when (year) {
                        YearFilterOption.ALL -> true
                        YearFilterOption.Y2026 -> parsedYear == 2026
                        YearFilterOption.Y2025 -> parsedYear == 2025
                        YearFilterOption.Y2024 -> parsedYear == 2024
                        YearFilterOption.Y2023 -> parsedYear == 2023
                        YearFilterOption.D2020S -> parsedYear in 2020..2029
                        YearFilterOption.D2010S -> parsedYear in 2010..2019
                        YearFilterOption.D2000S -> parsedYear in 2000..2009
                        YearFilterOption.CLASSIC -> parsedYear < 2000
                    }
                }
            }

            val fanOk = if (!fanMadeOnly) {
                true
            } else {
                val src = item.sourceAddonName.orEmpty()
                val isCommunityAddon = src.isNotBlank() && defaultAddonNames.none { it.equals(src, ignoreCase = true) }
                val text = "${item.name} ${item.description.orEmpty()} ${item.genres.joinToString(" ")}".lowercase()
                val hasFanKeyword = listOf("fan film", "fan edit", "fan made", "fan-made", "fanmade", "web series", "short film", "indie")
                    .any { text.contains(it) }
                isCommunityAddon || hasFanKeyword
            }

            typeOk && genreOk && yearOk && fanOk
        }

        return when (sortBy) {
            SortOption.DEFAULT -> filtered
            SortOption.NEWEST -> filtered.sortedByDescending { extractYear(it.releaseInfo) ?: 0 }
            SortOption.RATING -> filtered.sortedByDescending { it.imdbRating?.toDoubleOrNull() ?: 0.0 }
            SortOption.TITLE_ASC -> filtered.sortedBy { it.name.lowercase() }
        }
    }

    companion object {
        private val YEAR_REGEX = Regex("(19\\d{2}|20\\d{2})")
        fun extractYear(releaseInfo: String?): Int? {
            if (releaseInfo.isNullOrBlank()) return null
            return YEAR_REGEX.find(releaseInfo)?.value?.toIntOrNull()
        }
    }
}


data class ExtraDescriptor(
    val name: String,
    val isRequired: Boolean = false,
)

data class ResourceDescriptor(
    val name: String,
    val types: List<String> = emptyList(),
    val idPrefixes: List<String> = emptyList(),
)

data class CatalogDescriptor(
    val type: String,
    val id: String,
    val name: String,
    val extra: List<ExtraDescriptor> = emptyList(),
) {
    fun supportsSearch(): Boolean = extra.any { it.name.equals("search", ignoreCase = true) }
    fun requiresExtra(): Boolean = extra.any { it.isRequired }
}

data class AddonManifest(
    val id: String,
    val name: String,
    val version: String,
    val description: String = "",
    val logo: String? = null,
    val types: List<String> = emptyList(),
    val resources: List<ResourceDescriptor> = emptyList(),
    val catalogs: List<CatalogDescriptor> = emptyList(),
    val idPrefixes: List<String> = emptyList(),
) {
    fun hasResource(resourceName: String): Boolean =
        resources.any { it.name.equals(resourceName, ignoreCase = true) }

    fun supportsResource(resourceName: String, type: String, itemId: String? = null): Boolean {
        val matching = resources.filter { it.name.equals(resourceName, ignoreCase = true) }
        if (matching.isEmpty()) return false
        return matching.any { res ->
            val allowedTypes = res.types.ifEmpty { types }
            val typeOk = allowedTypes.isEmpty() || allowedTypes.any { it.equals(type, ignoreCase = true) }
            val prefixes = res.idPrefixes.ifEmpty { idPrefixes }
            val prefixOk = itemId == null || prefixes.isEmpty() || prefixes.any { itemId.startsWith(it) }
            typeOk && prefixOk
        }
    }
}

@Immutable
data class InstalledAddon(
    val manifestUrl: String,
    val baseUrl: String,
    val manifest: AddonManifest,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false,
)

@Immutable
data class TrailerInfo(
    val source: String,
    val type: String = "Trailer",
    val title: String? = null,
) {
    val youtubeEmbedUrl: String
        get() = "https://www.youtube.com/embed/$source?autoplay=1&rel=0&playsinline=1"
    val youtubeWatchUrl: String
        get() = "https://www.youtube.com/watch?v=$source"
}

@Immutable
data class MetaItem(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
    val genres: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val runtime: String? = null,
    val country: String? = null,
    val videos: List<VideoEpisode> = emptyList(),
    val trailers: List<TrailerInfo> = emptyList(),
    val sourceAddonName: String? = null,
) {
    val isSeries: Boolean get() = type.equals("series", ignoreCase = true)
    val isAnime: Boolean get() = type.equals("anime", ignoreCase = true)
    val isEpisodic: Boolean get() = isSeries || isAnime
    val displayYear: String?
        get() = releaseInfo?.trim()?.takeIf { it.isNotEmpty() }
    val displayRating: String?
        get() = imdbRating?.trim()?.takeIf { it.isNotEmpty() && it != "0" && it != "0.0" }
    val primaryTrailer: TrailerInfo?
        get() = trailers.firstOrNull { it.type.equals("Trailer", ignoreCase = true) }
            ?: trailers.firstOrNull()
}

@Immutable
data class VideoEpisode(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val released: String? = null,
    val thumbnail: String? = null,
    val overview: String? = null,
)

enum class StreamKind(val badge: String) {
    HLS("HLS"),
    MP4("MP4"),
    DIRECT("DIRETO"),
    EXTERNAL("EXTERNO"),
    TORRENT("TORRENT"),
}

enum class ExternalPlayerOption(
    val id: String,
    val label: String,
    val description: String,
    val packageName: String?,
) {
    VLC(
        id = "vlc",
        label = "VLC Media Player",
        description = "Recomendado • Gratuito e leve",
        packageName = "org.videolan.vlc",
    ),
    TORRSERVE(
        id = "torrserve",
        label = "TorrServe",
        description = "Especializado em streaming P2P / Torrent",
        packageName = "ru.yourok.torrserve",
    ),
    ASK_ANDROID(
        id = "ask",
        label = "Perguntar sempre ao Android",
        description = "Exibir seletor do sistema ao abrir Magnet",
        packageName = null,
    );

    companion object {
        fun fromId(id: String?): ExternalPlayerOption =
            entries.firstOrNull { it.id == id } ?: VLC
    }
}

enum class P2pPhase {
    IDLE,
    CONNECTING,
    FETCHING_METADATA,
    BUFFERING,
    READY,
    ERROR,
}

@Immutable
data class P2pBufferState(
    val phase: P2pPhase = P2pPhase.IDLE,
    val progressPercent: Int = 0,
    val downloadRateBytesPerSec: Long = 0L,
    val connectedPeers: Int = 0,
    val totalSeeds: Int = 0,
    val fileName: String? = null,
    val fileSizeBytes: Long = 0L,
    val downloadedFileBytes: Long = 0L,
    val streamUrl: String? = null,
    val errorMessage: String? = null,
) {
    val formattedSpeed: String
        get() = when {
            downloadRateBytesPerSec >= 1024L * 1024L ->
                String.format(java.util.Locale.US, "%.1f MB/s", downloadRateBytesPerSec / (1024.0 * 1024.0))
            downloadRateBytesPerSec >= 1024L ->
                String.format(java.util.Locale.US, "%d KB/s", downloadRateBytesPerSec / 1024L)
            else -> "$downloadRateBytesPerSec B/s"
        }
}

@Immutable
data class ResolvedStream(
    val id: String,
    val addonName: String,
    val name: String,
    val title: String,
    val url: String?,
    val externalUrl: String?,
    val infoHash: String?,
    val kind: StreamKind,
    val isDirectPlayable: Boolean,
    val fileIdx: Int? = null,
    val trackers: List<String> = emptyList(),
    val magnetUri: String? = null,
    val requestHeaders: Map<String, String> = emptyMap(),
) {
    val isP2pPlayable: Boolean
        get() = !extractCleanInfoHash().isNullOrBlank() ||
            magnetUri?.trim()?.startsWith("magnet:", ignoreCase = true) == true

    fun extractCleanInfoHash(): String? {
        val raw = infoHash?.trim().orEmpty()
        if (raw.isEmpty()) {
            val mag = magnetUri?.trim().orEmpty()
            val match = BTIH_IN_MAGNET_REGEX.find(mag)
            return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { isValidInfoHash(it) }
        }
        val stripped = raw
            .removePrefix("magnet:?xt=urn:btih:")
            .removePrefix("MAGNET:?XT=URN:BTIH:")
            .removePrefix("urn:btih:")
            .removePrefix("URN:BTIH:")
            .substringBefore('&')
            .substringBefore('?')
            .trim()
        return stripped.takeIf { isValidInfoHash(it) }
    }

    fun buildMagnetUri(
        mediaTitle: String,
        extraTrackers: List<String> = emptyList(),
    ): String? {
        val allTrackers = (trackers + extraTrackers)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val existingMagnet = magnetUri?.trim()?.takeIf {
            it.startsWith("magnet:", ignoreCase = true) &&
                it.contains("xt=urn:", ignoreCase = true)
        }
        if (existingMagnet != null) {
            if (allTrackers.isEmpty()) return existingMagnet
            val sb = StringBuilder(existingMagnet)
            for (tr in allTrackers) {
                val enc = java.net.URLEncoder.encode(tr, "UTF-8").replace("+", "%20")
                if (!existingMagnet.contains(enc, ignoreCase = true) &&
                    !existingMagnet.contains(tr, ignoreCase = true)
                ) {
                    sb.append("&tr=").append(enc)
                }
            }
            return sb.toString()
        }

        val hash = extractCleanInfoHash() ?: return null
        val encodedTitle = java.net.URLEncoder.encode(
            mediaTitle.ifBlank { title.ifBlank { name.ifBlank { hash } } },
            "UTF-8",
        ).replace("+", "%20")
        return buildString {
            append("magnet:?xt=urn:btih:").append(hash)
            append("&dn=").append(encodedTitle)
            for (tr in allTrackers) {
                val enc = java.net.URLEncoder.encode(tr, "UTF-8").replace("+", "%20")
                append("&tr=").append(enc)
            }
        }
    }

    companion object {
        private val BTIH_IN_MAGNET_REGEX = Regex("xt=urn:btih:([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)
        private val HEX_HASH_REGEX = Regex("^[0-9a-fA-F]{40}$")
        private val BASE32_HASH_REGEX = Regex("^[A-Za-z2-7]{32}$")

        fun isValidInfoHash(candidate: String): Boolean =
            HEX_HASH_REGEX.matches(candidate) || BASE32_HASH_REGEX.matches(candidate)
    }

}

@Immutable
data class CatalogSection(
    val key: String,
    val addonName: String,
    val addonBaseUrl: String,
    val catalog: CatalogDescriptor,
    val displayTitle: String,
    val items: List<MetaItem> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val nextSkip: Int = 50,
    val hasMore: Boolean = true,
    val errorMessage: String? = null,
)

sealed interface DetailUiState {
    data object Idle : DetailUiState
    data class Loading(val preview: MetaItem) : DetailUiState
    data class Success(val meta: MetaItem) : DetailUiState
    data class Error(val preview: MetaItem, val message: String) : DetailUiState
}

sealed interface StreamsUiState {
    data object Idle : StreamsUiState
    data object Loading : StreamsUiState
    data class Success(val streams: List<ResolvedStream>, val queriedAddonCount: Int) : StreamsUiState
    data class Error(val message: String) : StreamsUiState
}

@Immutable
data class SubtitleTrack(
    val id: String,
    val addonName: String,
    val url: String,
    val lang: String,
    val displayLang: String,
) {
    val isPortuguese: Boolean
        get() = lang.lowercase().let {
            it == "por" || it == "pt" || it.startsWith("pt-") || it.startsWith("pt_") || it.contains("pob")
        }
}

sealed interface SubtitlesUiState {
    data object Idle : SubtitlesUiState
    data object Loading : SubtitlesUiState
    data class Success(val subtitles: List<SubtitleTrack>, val queriedAddonCount: Int) : SubtitlesUiState
    data class Error(val message: String) : SubtitlesUiState
}

sealed interface AddonInstallState {
    data object Idle : AddonInstallState
    data object Installing : AddonInstallState
    data class Success(val addonName: String) : AddonInstallState
    data class Error(val message: String) : AddonInstallState
}

@Immutable
data class AddonConnectionTestState(
    val isTesting: Boolean = false,
    val success: Boolean? = null,
    val baseUrl: String = "",
    val routeUsed: String? = null,
    val catalogCount: Int = 0,
    val streamCount: Int = 0,
    val supportsStreams: Boolean = false,
    val message: String? = null,
)
