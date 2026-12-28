package com.example.data.model

import androidx.compose.runtime.Immutable

const val MAX_PROFILES = 4
const val MAX_FAVORITES = 120
const val MAX_CONTINUE_WATCHING = 60

const val TV_PAIRING_APP_BASE_URL =
    "https://ais-pre-v2allj5xzlqwtkutbj7sal-970326545926.us-east1.run.app"

enum class AuthSessionMode {
    UNDECIDED,
    GOOGLE,
    PAIRED_TV,
    GUEST,
}

@Immutable
data class PairedTvAccount(
    val uid: String,
    val email: String? = null,
    val displayName: String? = null,
    val photoUrl: String? = null,
    val syncToken: String? = null,
    val syncId: String? = null,
)

enum class ProfileAvatar(val id: String, val label: String) {
    MOVIE("movie", "Cinema"),
    STAR("star", "Estrela"),
    HEART("heart", "Favorito"),
    GAME("game", "Gamer"),
    ROCKET("rocket", "Sci-Fi"),
    MUSIC("music", "Música"),
    PETS("pets", "Pet"),
    PERSON("person", "Clássico");

    companion object {
        fun fromId(id: String?): ProfileAvatar =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MOVIE
    }
}

@Immutable
data class FavoriteItem(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
) {
    val uniqueKey: String get() = "$type:$id"

    fun toMetaItem(): MetaItem = MetaItem(
        id = id,
        type = type,
        name = name,
        poster = poster,
        background = background,
        releaseInfo = releaseInfo,
        imdbRating = imdbRating,
    )

    companion object {
        fun fromMetaItem(meta: MetaItem): FavoriteItem = FavoriteItem(
            id = meta.id,
            type = meta.type,
            name = meta.name,
            poster = meta.poster,
            background = meta.background,
            releaseInfo = meta.releaseInfo,
            imdbRating = meta.imdbRating,
        )
    }
}

@Immutable
data class ContinueWatchingEntry(
    val key: String,
    val mediaId: String,
    val mediaType: String,
    val title: String,
    val poster: String? = null,
    val background: String? = null,
    val episodeId: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val streamUrl: String? = null,
    val streamInfoHash: String? = null,
    val streamMagnetUri: String? = null,
    val streamAddonName: String? = null,
    val streamName: String? = null,
    val streamTitle: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val episodeBadge: String?
        get() = if (season != null && episode != null) "T$season:E$episode" else null

    fun toMetaItem(): MetaItem = MetaItem(
        id = mediaId,
        type = mediaType,
        name = title,
        poster = poster,
        background = background,
    )

    fun toResolvedStream(): ResolvedStream? {
        val url = streamUrl?.takeIf { it.isNotBlank() }
        val hash = streamInfoHash?.takeIf { it.isNotBlank() }
        val magnet = streamMagnetUri?.takeIf { it.isNotBlank() }
        if (url == null && hash == null && magnet == null) return null
        val kind = when {
            url != null && url.contains(".m3u8", ignoreCase = true) -> StreamKind.HLS
            url != null && url.contains(".mp4", ignoreCase = true) -> StreamKind.MP4
            url != null -> StreamKind.DIRECT
            else -> StreamKind.TORRENT
        }
        return ResolvedStream(
            id = "resume_${key}_${url ?: hash ?: magnet}",
            addonName = streamAddonName ?: "CineStream",
            name = streamName ?: streamAddonName ?: "Continuar",
            title = streamTitle ?: title,
            url = url,
            externalUrl = null,
            infoHash = hash,
            kind = kind,
            isDirectPlayable = url != null,
            magnetUri = magnet,
        )
    }

    companion object {
        fun buildKey(mediaType: String, mediaId: String, season: Int?, episode: Int?): String =
            if (season != null && episode != null) {
                "$mediaType:$mediaId:S${season}E${episode}"
            } else {
                "$mediaType:$mediaId"
            }
    }
}

@Immutable
data class ViewingProfile(
    val id: String,
    val name: String,
    val avatarId: String = ProfileAvatar.MOVIE.id,
    val themePreferences: ThemePreferences = ThemePreferences(),
    val favorites: List<FavoriteItem> = emptyList(),
    val continueWatching: List<ContinueWatchingEntry> = emptyList(),
) {
    val avatar: ProfileAvatar get() = ProfileAvatar.fromId(avatarId)

    companion object {
        fun createDefault(id: String = "profile_main", name: String = "Principal"): ViewingProfile =
            ViewingProfile(
                id = id,
                name = name,
                avatarId = ProfileAvatar.MOVIE.id,
                themePreferences = ThemePreferences(),
            )
    }
}

enum class VideoQualityPref(val label: String, val maxHeightPx: Int) {
    AUTO("Auto", Int.MAX_VALUE),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480);

    companion object {
        fun fromName(name: String?): VideoQualityPref =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTO
    }
}

enum class SubtitleSizePref(val labelPt: String, val textSizeSp: Float) {
    SMALL("Pequeno", 14f),
    MEDIUM("Médio", 18f),
    LARGE("Grande", 23f),
    EXTRA_LARGE("Extra Grande", 28f);

    fun stepped(delta: Int): SubtitleSizePref {
        val idx = entries.indexOf(this)
        val next = (idx + delta).coerceIn(0, entries.lastIndex)
        return entries[next]
    }

    companion object {
        fun fromName(name: String?): SubtitleSizePref =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MEDIUM
    }
}

enum class SubtitleColorPref(val labelPt: String, val argb: Long) {
    WHITE("Branco", 0xFFFFFFFFL),
    YELLOW("Amarelo", 0xFFFDE047L),
    CYAN("Ciano", 0xFF38BDF8L);

    companion object {
        fun fromName(name: String?): SubtitleColorPref =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: WHITE
    }
}

enum class SubtitleBgPref(val labelPt: String) {
    TRANSPARENT("Transparente"),
    SHADOW("Sombra"),
    BLACK_BOX("Caixa Preta");

    companion object {
        fun fromName(name: String?): SubtitleBgPref =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SHADOW
    }
}

enum class DeviceInterfaceMode(val labelPt: String, val descriptionPt: String) {
    AUTO("Automático (Recomendado)", "Detecta celular ou Smart TV automaticamente"),
    MOBILE("Celular (Toque)", "Barra superior compacta e gestos de toque no player"),
    TV("Smart TV (Controle Remoto)", "Barra lateral esquerda, anel de foco e setas D-Pad");

    companion object {
        fun fromName(name: String?): DeviceInterfaceMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTO
    }
}

enum class TvUiZoomLevel(val label: String, val scale: Float) {
    ZOOM_70("70%", 0.70f),
    ZOOM_80("80%", 0.80f),
    ZOOM_90("90%", 0.90f),
    ZOOM_100("100%", 1.00f);

    companion object {
        fun fromName(name: String?): TvUiZoomLevel =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ZOOM_80
    }
}

@Immutable
data class PlayerAdvancedSettings(
    val autoPlayNextEpisode: Boolean = true,
    val showSkipIntroButton: Boolean = true,
    val preferredQuality: VideoQualityPref = VideoQualityPref.AUTO,
    val keepScreenOn: Boolean = true,
    val subtitleSize: SubtitleSizePref = SubtitleSizePref.MEDIUM,
    val subtitleColor: SubtitleColorPref = SubtitleColorPref.WHITE,
    val subtitleBackground: SubtitleBgPref = SubtitleBgPref.SHADOW,
    val wifiOnlyDownloads: Boolean = true,
    val dataSaverMode: Boolean = false,
    val parentalPin: String? = null,
    val lockAdultContent: Boolean = false,
    val lockAddonManager: Boolean = false,
    val interfaceMode: DeviceInterfaceMode = DeviceInterfaceMode.AUTO,
    val tvUiZoom: TvUiZoomLevel = TvUiZoomLevel.ZOOM_80,
    val tvLowRamLiteMode: Boolean? = null,
) {
    val isParentalPinEnabled: Boolean
        get() = !parentalPin.isNullOrBlank() && parentalPin.length == 4

    fun effectiveLiteMode(isTvMode: Boolean): Boolean = tvLowRamLiteMode ?: isTvMode
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
}

@Immutable
data class DownloadedItem(
    val id: String,
    val mediaId: String,
    val mediaType: String,
    val title: String,
    val poster: String? = null,
    val background: String? = null,
    val episodeId: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val streamAddonName: String,
    val qualityLabel: String,
    val localFilePath: String,
    val sourceUrl: String? = null,
    val magnetUri: String? = null,
    val infoHash: String? = null,
    val fileIdx: Int? = null,
    val isHls: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() = when {
            status == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    val episodeBadge: String?
        get() = if (season != null && episode != null) "T$season:E$episode" else null

    fun toResolvedStream(): ResolvedStream = ResolvedStream(
        id = "offline_$id",
        addonName = "$streamAddonName (Offline)",
        name = qualityLabel.ifBlank { "Offline" },
        title = episodeTitle?.let { "$title • $it" } ?: title,
        url = java.io.File(localFilePath).toURI().toString(),
        externalUrl = null,
        infoHash = null,
        kind = if (isHls) StreamKind.HLS else StreamKind.MP4,
        isDirectPlayable = true,
    )

    companion object {
        fun buildId(mediaType: String, mediaId: String, season: Int?, episode: Int?): String {
            val base = "${mediaType}_${mediaId}_${season ?: 0}_${episode ?: 0}"
            return base.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        }
    }
}

@Immutable
data class StorageBreakdown(
    val cacheBytes: Long = 0L,
    val offlineDownloadsBytes: Long = 0L,
) {
    val totalBytes: Long get() = cacheBytes + offlineDownloadsBytes
}

sealed interface GitHubUpdateState {
    data object Idle : GitHubUpdateState
    data object Checking : GitHubUpdateState
    data class UpToDate(val versionName: String, val checkedUrl: String) : GitHubUpdateState
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseNotes: String,
        val releaseUrl: String,
    ) : GitHubUpdateState
    data class Error(val message: String) : GitHubUpdateState
}

@Immutable
data class ParsedBackupData(
    val addons: List<InstalledAddon>,
    val language: AppLanguageLike? = null,
    val useCorsProxy: Boolean = false,
    val corsProxyPrefix: String = "",
    val profiles: List<ViewingProfile> = emptyList(),
    val activeProfileId: String? = null,
    val advancedSettings: PlayerAdvancedSettings = PlayerAdvancedSettings(),
)

enum class AppLanguageLike(val code: String) {
    PT_BR("pt-BR"),
    EN("en"),
    ES("es");

    companion object {
        fun fromCode(code: String?): AppLanguageLike =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PT_BR
    }
}

fun isAdultContentMeta(meta: MetaItem): Boolean {
    val hay = buildString {
        append(meta.name).append(' ')
        append(meta.description.orEmpty()).append(' ')
        append(meta.sourceAddonName.orEmpty()).append(' ')
        meta.genres.forEach { append(it).append(' ') }
    }.lowercase()
    return ADULT_KEYWORDS.any { hay.contains(it) }
}

private val ADULT_KEYWORDS = listOf(
    "adult", "+18", "18+", "xxx", "erotic", "erótico", "erotico",
    "hentai", "porn", "nsfw", "x-rated", "nc-17"
)

