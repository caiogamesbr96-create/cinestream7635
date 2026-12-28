package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.APP_VERSION
import com.example.data.model.AddonManifest
import com.example.data.model.AppLanguageLike
import com.example.data.model.DEFAULT_GITHUB_RELEASES_LATEST_URL
import com.example.data.model.DEFAULT_GITHUB_VERSION_JSON_URL
import com.example.data.model.DeviceInterfaceMode
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedItem
import com.example.data.model.FENIX_FLIX_MANIFEST_URL
import com.example.data.model.GitHubUpdateState
import com.example.data.model.HomeFilter
import com.example.data.model.InstalledAddon
import com.example.data.model.KING_CINE_MANIFEST_URL
import com.example.data.model.KYDRA_WEB_MANIFEST_URL
import com.example.data.model.MetaItem
import com.example.data.firebase.TvPairingRepository
import com.example.data.model.P2pPhase
import com.example.data.model.PairedTvAccount
import com.example.data.model.TV_PAIRING_APP_BASE_URL
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.ResolvedStream
import com.example.data.model.StreamKind
import com.example.data.model.SubtitleBgPref
import com.example.data.model.SubtitleColorPref
import com.example.data.model.SubtitleSizePref
import com.example.data.model.TvUiZoomLevel
import com.example.data.model.VideoQualityPref
import com.example.data.model.ViewingProfile
import com.example.data.model.isAdultContentMeta
import com.example.data.model.isFenixFlixAddon
import com.example.data.model.isKingCineAddon
import com.example.data.model.isKydraWebAddon
import com.example.data.network.StremioApiClient
import com.example.data.p2p.NativeTorrentStreamer
import com.example.data.repository.AddonStorageRepository
import com.example.ui.i18n.AppLanguage
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import com.example.ui.util.TvFocusGroup
import com.example.ui.util.TvSpatialNavigator
import com.example.ui.util.TvSpatialNode
import com.example.ui.util.optimizeImageUrlForLite
import com.example.ui.util.resolveIsTvLiteMode
import com.example.ui.util.resolveIsTvMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CineStreamFeaturesTest {

    @Test
    fun `subtitle size stepper clamps cleanly between SMALL and EXTRA_LARGE`() {
        assertEquals(SubtitleSizePref.SMALL, SubtitleSizePref.SMALL.stepped(-1))
        assertEquals(SubtitleSizePref.MEDIUM, SubtitleSizePref.SMALL.stepped(1))
        assertEquals(SubtitleSizePref.LARGE, SubtitleSizePref.MEDIUM.stepped(1))
        assertEquals(SubtitleSizePref.EXTRA_LARGE, SubtitleSizePref.EXTRA_LARGE.stepped(1))
    }

    @Test
    fun `downloaded item produces playable file uri stream`() {
        val item = DownloadedItem(
            id = DownloadedItem.buildId("movie", "tt1234567", null, null),
            mediaId = "tt1234567",
            mediaType = "movie",
            title = "Filme Teste",
            streamAddonName = "FenixFlix",
            qualityLabel = "1080p MP4",
            localFilePath = "/data/user/0/com.aistudio.cinestream.stremq/files/offline_downloads/test.mp4",
            status = DownloadStatus.COMPLETED,
        )
        val resolved = item.toResolvedStream()
        assertTrue(resolved.isDirectPlayable)
        assertEquals(StreamKind.MP4, resolved.kind)
        assertTrue(resolved.url.orEmpty().startsWith("file:/"))
        assertEquals("FenixFlix (Offline)", resolved.addonName)
    }

    @Test
    fun `adult content filter identifies adult metadata keywords`() {
        val familyFilm = MetaItem(
            id = "tt01",
            type = "movie",
            name = "Aventura Espacial",
            genres = listOf("Action", "Sci-Fi"),
        )
        val adultFilm = MetaItem(
            id = "tt02",
            type = "movie",
            name = "Adult Film +18",
            genres = listOf("Erotic"),
        )
        assertFalse(isAdultContentMeta(familyFilm))
        assertTrue(isAdultContentMeta(adultFilm))
    }

    @Test
    fun `backup json export and import round-trips settings profiles and addons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)
        val addons = listOf(repo.defaultFenixFlixAddon(), repo.defaultCinemetaAddon())
        val profiles = listOf(ViewingProfile.createDefault("p1", "Sala"))
        val adv = PlayerAdvancedSettings(
            autoPlayNextEpisode = false,
            showSkipIntroButton = true,
            preferredQuality = VideoQualityPref.P720,
            keepScreenOn = true,
            subtitleSize = SubtitleSizePref.LARGE,
            subtitleColor = SubtitleColorPref.YELLOW,
            subtitleBackground = SubtitleBgPref.BLACK_BOX,
            wifiOnlyDownloads = false,
            dataSaverMode = true,
            parentalPin = "4321",
            lockAdultContent = true,
            lockAddonManager = true,
            interfaceMode = DeviceInterfaceMode.TV,
            tvUiZoom = TvUiZoomLevel.ZOOM_90,
        )

        val json = repo.exportBackupJson(
            addons = addons,
            language = AppLanguage.EN,
            useCorsProxy = true,
            corsProxyPrefix = "https://proxy.example.com/?url=",
            profiles = profiles,
            activeProfileId = "p1",
            advancedSettings = adv,
        )

        val parsedResult = repo.parseBackupJson(json)
        assertTrue(parsedResult.isSuccess)
        val parsed = parsedResult.getOrThrow()
        assertEquals(2, parsed.addons.size)
        assertEquals(AppLanguageLike.EN, parsed.language)
        assertTrue(parsed.useCorsProxy)
        assertEquals("https://proxy.example.com/?url=", parsed.corsProxyPrefix)
        assertEquals(1, parsed.profiles.size)
        assertEquals("Sala", parsed.profiles.first().name)
        assertEquals(VideoQualityPref.P720, parsed.advancedSettings.preferredQuality)
        assertEquals(SubtitleColorPref.YELLOW, parsed.advancedSettings.subtitleColor)
        assertEquals(SubtitleBgPref.BLACK_BOX, parsed.advancedSettings.subtitleBackground)
        assertEquals("4321", parsed.advancedSettings.parentalPin)
        assertTrue(parsed.advancedSettings.lockAdultContent)
        assertTrue(parsed.advancedSettings.lockAddonManager)
        assertTrue(parsed.advancedSettings.dataSaverMode)
        assertFalse(parsed.advancedSettings.wifiOnlyDownloads)
        assertEquals(DeviceInterfaceMode.TV, parsed.advancedSettings.interfaceMode)
        assertEquals(TvUiZoomLevel.ZOOM_90, parsed.advancedSettings.tvUiZoom)
    }

    @Test
    fun `stremio api client uses generous timeouts without premature abort`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = StremioApiClient(context.cacheDir)
        assertEquals(25_000, client.httpClient.connectTimeoutMillis)
        assertEquals(45_000, client.httpClient.readTimeoutMillis)
        assertEquals(60_000, client.httpClient.callTimeoutMillis)
    }

    @Test
    fun `baseUrl extraction preserves config path and builds clean routes without double slashes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = StremioApiClient(context.cacheDir)

        assertEquals(
            "https://dominio.com",
            client.extractBaseUrl("https://dominio.com/manifest.json"),
        )
        assertEquals(
            "https://dominio.com/config",
            client.extractBaseUrl("https://dominio.com/config/manifest.json"),
        )
        assertEquals(
            "https://dominio.com/abc/def",
            client.extractBaseUrl("https://dominio.com/abc/def//manifest.json?foo=bar"),
        )
        assertEquals(
            "https://dominio.com/config/catalog/movie/top.json",
            client.buildRouteUrl("https://dominio.com/config/", "catalog", "movie", "top"),
        )
        assertEquals(
            "https://dominio.com/config/meta/series/tt0903747.json",
            client.buildRouteUrl("https://dominio.com/config/manifest.json", "meta", "series", "tt0903747"),
        )
        assertEquals(
            "https://dominio.com/config/stream/movie/tt0133093.json",
            client.buildRouteUrl("https://dominio.com/config//", "/stream/", "movie", "tt0133093"),
        )
        assertEquals(
            "https://dominio.com/config/subtitles/movie/tt0133093.json",
            client.buildRouteUrl("https://dominio.com/config", "subtitles", "movie", "tt0133093"),
        )
    }

    @Test
    fun `allorigins payload parser extracts nested json contents`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = StremioApiClient(context.cacheDir)
        val wrapped = """{"contents":"{\"id\":\"com.test\",\"name\":\"Addon\"}","status":{"http_code":200}}"""
        val extracted = client.parseAllOriginsPayload(wrapped)
        assertEquals("""{"id":"com.test","name":"Addon"}""", extracted)
    }

    @Test
    fun `empty cors proxy prefix uses direct addon https url without prefix`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = StremioApiClient(context.cacheDir)
        val target = "https://v3-cinemeta.strem.io/catalog/movie/top.json"

        client.useCorsProxy = true
        client.corsProxyPrefix = ""
        assertEquals(target, client.resolveRequestUrl(target))

        client.corsProxyPrefix = "   "
        assertEquals(target, client.resolveRequestUrl(target))

        client.corsProxyPrefix = "https://proxy.example.com/?url="
        assertTrue(client.resolveRequestUrl(target).startsWith("https://proxy.example.com/?url=https%3A"))

        client.useCorsProxy = false
        assertEquals(target, client.resolveRequestUrl(target))
    }

    @Test
    fun `github versao json parser detects newer semantic version and release url`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = StremioApiClient(context.cacheDir)

        assertEquals("1.3.0", APP_VERSION)
        assertEquals(
            "https://raw.githubusercontent.com/caiogamesbr96-create/cinestream/main/versao.json",
            DEFAULT_GITHUB_VERSION_JSON_URL,
        )
        assertTrue(client.isVersionNewer("1.4.0", APP_VERSION))
        assertTrue(client.isVersionNewer("v1.3.1", APP_VERSION))
        assertFalse(client.isVersionNewer("1.3.0", APP_VERSION))
        assertFalse(client.isVersionNewer("1.2.9", APP_VERSION))

        val json = """
            {
              "version": "1.4.0",
              "notes": "Melhorias no player e correções.",
              "releaseUrl": "https://github.com/caiogamesbr96-create/cinestream/releases/tag/v1.4.0"
            }
        """.trimIndent()
        val parsed = client.parseVersionJsonResponse(
            body = json,
            sourceUrl = DEFAULT_GITHUB_VERSION_JSON_URL,
            currentVersionName = APP_VERSION,
        )
        assertTrue(parsed is GitHubUpdateState.UpdateAvailable)
        val available = parsed as GitHubUpdateState.UpdateAvailable
        assertEquals("1.4.0", available.latestVersion)
        assertEquals("Melhorias no player e correções.", available.releaseNotes)
        assertEquals("https://github.com/caiogamesbr96-create/cinestream/releases/tag/v1.4.0", available.releaseUrl)

        val fallbackParsed = client.parseVersionJsonResponse(
            body = """{"version":"1.4.0","notes":"Nova versão"}""",
            sourceUrl = DEFAULT_GITHUB_VERSION_JSON_URL,
            currentVersionName = APP_VERSION,
        )
        assertTrue(fallbackParsed is GitHubUpdateState.UpdateAvailable)
        assertEquals(
            DEFAULT_GITHUB_RELEASES_LATEST_URL,
            (fallbackParsed as GitHubUpdateState.UpdateAvailable).releaseUrl,
        )

        val upToDate = client.parseVersionJsonResponse(
            body = """{"version":"1.3.0","notes":"Atual"}""",
            sourceUrl = DEFAULT_GITHUB_VERSION_JSON_URL,
            currentVersionName = APP_VERSION,
        )
        assertTrue(upToDate is GitHubUpdateState.UpToDate)

        // Dedicated Animes tab & episodic meta support
        assertTrue(HomeFilter.entries.contains(HomeFilter.ANIMES))
        assertEquals("anime", HomeFilter.ANIMES.typeKey)
        val animeItem = MetaItem(id = "kitsu:1", type = "anime", name = "Sample Anime")
        assertTrue(animeItem.isAnime)
        assertTrue(animeItem.isEpisodic)
        assertFalse(animeItem.isSeries)
    }

    @Test
    fun `repository keeps empty cors prefix and migrates old github slug to versao json default`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)

        repo.saveCorsProxySettings(enabled = true, prefix = "")
        val (enabled, prefix) = repo.loadCorsProxySettings()
        assertTrue(enabled)
        assertEquals("", prefix)

        repo.saveGitHubRepoSlug("Stremio/stremio-android-tv")
        assertEquals(DEFAULT_GITHUB_VERSION_JSON_URL, repo.loadGitHubRepoSlug())

        val customUrl = "https://raw.githubusercontent.com/user/repo/main/versao.json"
        repo.saveGitHubRepoSlug(customUrl)
        assertEquals(customUrl, repo.loadGitHubRepoSlug())
    }

    @Test
    fun `repository prelinks fenixflix, live king cine, kydra web, and cinemeta`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)
        val loaded = repo.loadAddons()
        assertTrue(loaded.any { isFenixFlixAddon(it) && it.manifestUrl == FENIX_FLIX_MANIFEST_URL })
        assertTrue(loaded.any { isKingCineAddon(it) && it.manifestUrl == KING_CINE_MANIFEST_URL })
        assertTrue(loaded.any { isKydraWebAddon(it) && it.manifestUrl == KYDRA_WEB_MANIFEST_URL })
        assertTrue(loaded.any { it.manifest.name.equals("Cinemeta", ignoreCase = true) })
    }

    @Test
    fun `repository migrates broken legacy kingcine url to live endpoint on load`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)
        val legacyAddon = repo.defaultKingCineAddon().copy(
            manifestUrl = "https://kingcine.stremio.net/manifest.json",
            baseUrl = "https://kingcine.stremio.net",
        )
        repo.saveAddons(listOf(legacyAddon, repo.defaultCinemetaAddon()))
        val migrated = repo.loadAddons()
        val king = migrated.firstOrNull { isKingCineAddon(it) }
        assertEquals(KING_CINE_MANIFEST_URL, king?.manifestUrl)
        assertFalse(migrated.any { it.manifestUrl.contains("kingcine.stremio.net", ignoreCase = true) })
    }

    @Test
    fun `parseStream extracts proxyHeaders and buildMagnetUri sanitizes infoHash cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = StremioApiClient(context.cacheDir)
        val streamJson = org.json.JSONObject(
            """
            {
              "name": "King Cine HD",
              "title": "Canal Globo HD",
              "url": "https://cdn.example.com/live/index.m3u8",
              "headers": {"Referer": "https://player.example.com/"},
              "behaviorHints": {
                "proxyHeaders": {
                  "request": {"User-Agent": "CustomUA/1.0"}
                }
              }
            }
            """.trimIndent()
        )
        val parsed = client.parseStream(streamJson, "King Cine", 0)
        assertEquals("https://cdn.example.com/live/index.m3u8", parsed?.url)
        assertEquals(StreamKind.HLS, parsed?.kind)
        assertEquals("CustomUA/1.0", parsed?.requestHeaders?.get("User-Agent"))
        assertEquals("https://player.example.com/", parsed?.requestHeaders?.get("Referer"))

        val dirtyHashStream = ResolvedStream(
            id = "t1",
            addonName = "Torrentio",
            name = "1080p",
            title = "Filme 1080p",
            url = null,
            externalUrl = null,
            infoHash = "urn:btih:0123456789abcdef0123456789abcdef01234567&dn=ignored",
            kind = StreamKind.TORRENT,
            isDirectPlayable = false,
        )
        assertTrue(dirtyHashStream.isP2pPlayable)
        assertEquals(
            "0123456789abcdef0123456789abcdef01234567",
            dirtyHashStream.extractCleanInfoHash(),
        )
        val magnet = dirtyHashStream.buildMagnetUri("Meu Filme")
        assertTrue(magnet.orEmpty().startsWith("magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&dn="))

        val invalidStream = dirtyHashStream.copy(infoHash = "not-a-valid-hash", magnetUri = null)
        assertFalse(invalidStream.isP2pPlayable)
        assertNull(invalidStream.buildMagnetUri("Teste"))

        val streamer = NativeTorrentStreamer(context)
        streamer.startStream(invalidStream, "Teste")
        assertEquals(P2pPhase.ERROR, streamer.state.value.phase)
    }

    @Test
    fun `native torrent streamer uses port 8899 video endpoint and parses http range 206 headers`() {
        assertEquals("http://127.0.0.1:8899/video", NativeTorrentStreamer.LOCAL_STREAM_URL)
        assertEquals("torrent_stream", NativeTorrentStreamer.TORRENT_CACHE_DIR_NAME)
        assertTrue(NativeTorrentStreamer.DEFAULT_PUBLIC_TRACKERS.any { it.startsWith("udp://") })
        assertTrue(NativeTorrentStreamer.DEFAULT_PUBLIC_TRACKERS.any { it.startsWith("http://") })
        assertTrue(NativeTorrentStreamer.DEFAULT_PUBLIC_TRACKERS.any { it.startsWith("wss://") })

        val full = NativeTorrentStreamer.parseByteRange(null, 1000L)
        assertFalse(full.isPartial)
        assertTrue(full.isSatisfiable)
        assertEquals(0L, full.start)
        assertEquals(999L, full.end)

        val openEnd = NativeTorrentStreamer.parseByteRange("bytes=250-", 1000L)
        assertTrue(openEnd.isPartial)
        assertTrue(openEnd.isSatisfiable)
        assertEquals(250L, openEnd.start)
        assertEquals(999L, openEnd.end)

        val bounded = NativeTorrentStreamer.parseByteRange("bytes=100-199", 1000L)
        assertTrue(bounded.isPartial)
        assertTrue(bounded.isSatisfiable)
        assertEquals(100L, bounded.start)
        assertEquals(199L, bounded.end)

        val suffix = NativeTorrentStreamer.parseByteRange("bytes=-200", 1000L)
        assertTrue(suffix.isPartial)
        assertTrue(suffix.isSatisfiable)
        assertEquals(800L, suffix.start)
        assertEquals(999L, suffix.end)

        val invalid = NativeTorrentStreamer.parseByteRange("bytes=5000-", 1000L)
        assertFalse(invalid.isSatisfiable)
    }

    @Test
    fun `hybrid interface mode resolves auto mobile and tv accurately and persists`() = runBlocking {
        assertTrue(resolveIsTvMode(DeviceInterfaceMode.AUTO, isHardwareTv = true))
        assertFalse(resolveIsTvMode(DeviceInterfaceMode.AUTO, isHardwareTv = false))
        assertFalse(resolveIsTvMode(DeviceInterfaceMode.MOBILE, isHardwareTv = true))
        assertFalse(resolveIsTvMode(DeviceInterfaceMode.MOBILE, isHardwareTv = false))
        assertTrue(resolveIsTvMode(DeviceInterfaceMode.TV, isHardwareTv = true))
        assertTrue(resolveIsTvMode(DeviceInterfaceMode.TV, isHardwareTv = false))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)
        repo.saveAdvancedSettings(PlayerAdvancedSettings(interfaceMode = DeviceInterfaceMode.TV))
        assertEquals(DeviceInterfaceMode.TV, repo.loadAdvancedSettings().interfaceMode)
        repo.saveAdvancedSettings(PlayerAdvancedSettings(interfaceMode = DeviceInterfaceMode.MOBILE))
        assertEquals(DeviceInterfaceMode.MOBILE, repo.loadAdvancedSettings().interfaceMode)
        repo.saveAdvancedSettings(PlayerAdvancedSettings(interfaceMode = DeviceInterfaceMode.AUTO))
        assertEquals(DeviceInterfaceMode.AUTO, repo.loadAdvancedSettings().interfaceMode)
    }

    @Test
    fun `tv pairing code generator normalizer and qr urls work accurately`() {
        val codeRegex = Regex("^[0-9]{3}-[0-9]{3}$")
        repeat(20) {
            val generated = TvPairingRepository.generatePairingCode()
            assertTrue("Generated code $generated must match XXX-XXX numeric", codeRegex.matches(generated))
        }

        assertEquals("849-210", TvPairingRepository.normalizePairingCode("849210"))
        assertEquals("849-210", TvPairingRepository.normalizePairingCode(" 849-210 "))
        assertEquals(
            "849-210",
            TvPairingRepository.normalizePairingCode("meuapp://pair?code=849-210"),
        )
        assertEquals("X7K-92P", TvPairingRepository.normalizePairingCode("x7k92p"))
        assertEquals(
            "X7K-92P",
            TvPairingRepository.normalizePairingCode("$TV_PAIRING_APP_BASE_URL/?pair=x7k-92p"),
        )
        assertEquals(
            "M8N-45Q",
            TvPairingRepository.normalizePairingCode("cinestream://pair?code=m8n45q"),
        )
        assertEquals(null, TvPairingRepository.normalizePairingCode(""))
        assertEquals(null, TvPairingRepository.normalizePairingCode("ABC-12"))
        assertEquals(null, TvPairingRepository.normalizePairingCode("ABCDEFGH"))

        val pairingUrl = TvPairingRepository.buildPairingUrl("849210")
        assertEquals("meuapp://pair?code=849-210", pairingUrl)
        val qrUrl = TvPairingRepository.buildQrImageUrl(pairingUrl)
        assertTrue(qrUrl.startsWith("https://api.qrserver.com/v1/create-qr-code/?size="))
        assertTrue(qrUrl.contains("meuapp"))
        assertTrue(qrUrl.contains("849-210"))
    }

    @Test
    fun `paired tv account persists syncToken and syncId and clears cleanly in datastore`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)

        val account = PairedTvAccount(
            uid = "uid_tv_123",
            email = "sala@example.com",
            displayName = "TV da Sala",
            photoUrl = "https://example.com/photo.png",
            syncToken = "abcDEF1234567890_-abcDEF1234567890_-abcDEF1",
            syncId = "syncVaultId1234567890_-syncVaultId12345678",
        )
        repo.savePairedTvAccount(account)
        val loaded = repo.loadPairedTvAccount()
        assertEquals(account, loaded)
        assertEquals(account.syncToken, loaded?.syncToken)
        assertEquals(account.syncId, loaded?.syncId)

        repo.clearPairedTvAccount()
        assertEquals(null, repo.loadPairedTvAccount())
    }

    @Test
    fun `tv pairing sync token is 43 char url safe base64 and unique`() {
        val tokenA = TvPairingRepository.generateSyncToken()
        val tokenB = TvPairingRepository.generateSyncToken()
        assertEquals(43, tokenA.length)
        assertEquals(43, tokenB.length)
        assertTrue(tokenA.matches(Regex("^[A-Za-z0-9_-]{43}$")))
        assertTrue(tokenB.matches(Regex("^[A-Za-z0-9_-]{43}$")))
        assertTrue(tokenA != tokenB)
    }

    @Test
    fun `tv ui zoom defaults to 80 percent and persists all presets`() = runBlocking {
        assertEquals(TvUiZoomLevel.ZOOM_80, PlayerAdvancedSettings().tvUiZoom)
        assertEquals(0.70f, TvUiZoomLevel.ZOOM_70.scale, 0.001f)
        assertEquals(0.80f, TvUiZoomLevel.ZOOM_80.scale, 0.001f)
        assertEquals(0.90f, TvUiZoomLevel.ZOOM_90.scale, 0.001f)
        assertEquals(1.00f, TvUiZoomLevel.ZOOM_100.scale, 0.001f)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)
        TvUiZoomLevel.entries.forEach { preset ->
            repo.saveAdvancedSettings(PlayerAdvancedSettings(tvUiZoom = preset))
            assertEquals(preset, repo.loadAdvancedSettings().tvUiZoom)
        }
    }

    @Test
    fun `ultra lite tv box mode defaults on tv, respects manual override, and persists`() = runBlocking {
        val defaultSettings = PlayerAdvancedSettings()
        assertTrue(resolveIsTvLiteMode(defaultSettings, isTvMode = true))
        assertFalse(resolveIsTvLiteMode(defaultSettings, isTvMode = false))

        val forcedOff = PlayerAdvancedSettings(tvLowRamLiteMode = false)
        assertFalse(resolveIsTvLiteMode(forcedOff, isTvMode = true))

        val forcedOn = PlayerAdvancedSettings(tvLowRamLiteMode = true)
        assertTrue(resolveIsTvLiteMode(forcedOn, isTvMode = false))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AddonStorageRepository(context)
        repo.saveAdvancedSettings(PlayerAdvancedSettings(tvLowRamLiteMode = true))
        assertEquals(true, repo.loadAdvancedSettings().tvLowRamLiteMode)
        repo.saveAdvancedSettings(PlayerAdvancedSettings(tvLowRamLiteMode = false))
        assertEquals(false, repo.loadAdvancedSettings().tvLowRamLiteMode)
        repo.saveAdvancedSettings(PlayerAdvancedSettings(tvLowRamLiteMode = null))
        assertNull(repo.loadAdvancedSettings().tvLowRamLiteMode)
    }

    @Test
    fun `lite image optimizer downscales metahub and tmdb urls when active`() {
        val metahubLarge = "https://images.metahub.space/poster/large/tt0903747/img"
        val metahubOrig = "https://images.metahub.space/background/original/tt0903747/img"
        val tmdbPoster = "https://image.tmdb.org/t/p/w780/poster.jpg"
        val tmdbBackdrop = "https://image.tmdb.org/t/p/original/backdrop.jpg"

        assertEquals(
            "https://images.metahub.space/poster/small/tt0903747/img",
            optimizeImageUrlForLite(metahubLarge, isLiteMode = true, isBackdrop = false),
        )
        assertEquals(
            "https://images.metahub.space/background/small/tt0903747/img",
            optimizeImageUrlForLite(metahubOrig, isLiteMode = true, isBackdrop = true),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w300/poster.jpg",
            optimizeImageUrlForLite(tmdbPoster, isLiteMode = true, isBackdrop = false),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w500/backdrop.jpg",
            optimizeImageUrlForLite(tmdbBackdrop, isLiteMode = true, isBackdrop = true),
        )
        assertEquals(
            metahubLarge,
            optimizeImageUrlForLite(metahubLarge, isLiteMode = false, isBackdrop = false),
        )
        assertEquals(
            tmdbBackdrop,
            optimizeImageUrlForLite(tmdbBackdrop, isLiteMode = false, isBackdrop = true),
        )
    }

    @Test
    fun `stremio tv spatial navigator picks nearest geometric neighbor and dispatches ok action`() {
        val req1 = FocusRequester()
        val req2 = FocusRequester()
        val reqDown = FocusRequester()
        var okClicked = false

        val topLeft = TvSpatialNode(
            id = "c1",
            group = TvFocusGroup.CONTENT,
            layerKey = "main",
            bounds = Rect(100f, 100f, 220f, 260f),
            focusRequester = req1,
            isPreferredEntry = true,
            onOkAction = { okClicked = true },
        )
        val topRight = TvSpatialNode(
            id = "c2",
            group = TvFocusGroup.CONTENT,
            layerKey = "main",
            bounds = Rect(240f, 100f, 360f, 260f),
            focusRequester = req2,
        )
        val bottomLeft = TvSpatialNode(
            id = "c3",
            group = TvFocusGroup.CONTENT,
            layerKey = "main",
            bounds = Rect(100f, 300f, 220f, 460f),
            focusRequester = reqDown,
        )

        val candidates = listOf(topLeft, topRight, bottomLeft)
        assertEquals(
            "c2",
            TvSpatialNavigator.findNearestCandidate(topLeft.bounds, candidates - topLeft, FocusDirection.Right)?.id,
        )
        assertEquals(
            "c3",
            TvSpatialNavigator.findNearestCandidate(topLeft.bounds, candidates - topLeft, FocusDirection.Down)?.id,
        )
        assertEquals(
            "c1",
            TvSpatialNavigator.findNearestCandidate(topRight.bounds, candidates - topRight, FocusDirection.Left)?.id,
        )
        assertEquals(
            "c1",
            TvSpatialNavigator.findNearestCandidate(bottomLeft.bounds, candidates - bottomLeft, FocusDirection.Up)?.id,
        )
        assertNull(
            TvSpatialNavigator.findNearestCandidate(topLeft.bounds, candidates - topLeft, FocusDirection.Left),
        )

        val nav = TvSpatialNavigator()
        nav.registerOrUpdate(topLeft)
        nav.onFocused("c1")
        assertTrue(nav.hasActiveFocus())
        assertTrue(nav.triggerFocusedOk())
        assertTrue(okClicked)
    }
}
