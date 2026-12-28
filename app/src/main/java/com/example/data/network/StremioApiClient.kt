package com.example.data.network

import com.example.data.model.AddonManifest
import com.example.data.model.CatalogDescriptor
import com.example.data.model.ExtraDescriptor
import com.example.data.model.MetaItem
import com.example.data.model.ResolvedStream
import com.example.data.model.ResourceDescriptor
import com.example.data.model.StreamKind
import com.example.data.model.SubtitleTrack
import com.example.data.model.TrailerInfo
import com.example.data.model.VideoEpisode
import com.example.ui.i18n.AppLanguage
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class CachedEntry(val body: String, val timestampMs: Long)

class HttpStatusException(val code: Int, message: String) : IOException(message)

class StremioApiClient(cacheDir: File? = null) {

    private val httpCache: Cache? = cacheDir?.let {
        Cache(File(it, "stremio_http_cache"), 20L * 1024L * 1024L)
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder().apply {
        dispatcher(
            Dispatcher().apply {
                maxRequests = 48
                maxRequestsPerHost = 16
            }
        )
        connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        connectTimeout(25, TimeUnit.SECONDS)
        readTimeout(45, TimeUnit.SECONDS)
        writeTimeout(25, TimeUnit.SECONDS)
        callTimeout(60, TimeUnit.SECONDS)
        followRedirects(true)
        followSslRedirects(true)
        if (httpCache != null) {
            cache(httpCache)
        }
    }.build()

    private val proxyClient: OkHttpClient = httpClient.newBuilder()
        .cache(null)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    // Backwards-compatible internal alias
    private val client: OkHttpClient get() = httpClient

    // Lightweight in-memory TTL cache to make tab switching & reopening details instant
    private val responseCache = object : LruCache<String, CachedEntry>(120) {}

    fun clearCaches() {
        responseCache.evictAll()
        runCatching { httpCache?.evictAll() }
    }

    private fun getCachedResponse(url: String, ttlMs: Long): String? {
        val entry = responseCache.get(url) ?: return null
        val age = System.currentTimeMillis() - entry.timestampMs
        return if (age <= ttlMs) entry.body else null
    }

    private fun putCachedResponse(url: String, body: String) {
        // Skip caching extremely huge payloads (> 1.5 MB) to keep RAM usage lean
        if (body.length <= 1_500_000) {
            responseCache.put(url, CachedEntry(body, System.currentTimeMillis()))
        }
    }

    @Volatile
    var useCorsProxy: Boolean = false

    @Volatile
    var corsProxyPrefix: String = ""

    data class SmartFetchResult(
        val body: String,
        val routeUsed: String,
    )

    fun resolveRequestUrl(targetUrl: String): String {
        if (!useCorsProxy) return targetUrl
        val prefix = corsProxyPrefix.trim()
        if (prefix.isEmpty() ||
            (!prefix.startsWith("https://", ignoreCase = true) && !prefix.startsWith("http://", ignoreCase = true))
        ) {
            return targetUrl
        }
        val encodedTarget = URLEncoder.encode(targetUrl, "UTF-8")
        return "$prefix$encodedTarget"
    }

    fun buildRouteUrl(
        baseUrl: String,
        resource: String,
        type: String,
        id: String,
        extraSegment: String? = null,
    ): String {
        val cleanBase = extractBaseUrl(baseUrl).trimEnd('/')
        val cleanResource = resource.trim().trim('/')
        val encodedType = encodeSegment(type.trim().trim('/'))
        val encodedId = encodeSegment(id.trim().trim('/'))
        val suffix = if (!extraSegment.isNullOrBlank()) {
            val cleanExtra = extraSegment.trim().trim('/')
            "$cleanResource/$encodedType/$encodedId/$cleanExtra.json"
        } else {
            "$cleanResource/$encodedType/$encodedId.json"
        }
        val combined = "$cleanBase/$suffix"
        return collapseDuplicateSlashes(combined)
    }

    fun collapseDuplicateSlashes(url: String): String {
        val schemeIdx = url.indexOf("://")
        return if (schemeIdx >= 0) {
            val scheme = url.substring(0, schemeIdx + 3)
            val rest = url.substring(schemeIdx + 3).replace(Regex("/{2,}"), "/")
            "$scheme$rest"
        } else {
            url.replace(Regex("/{2,}"), "/")
        }
    }

    fun parseAllOriginsPayload(rawBody: String): String {
        val wrapper = JSONObject(rawBody)
        val contents = wrapper.optString("contents", "").trim()
        if (contents.isEmpty() || contents == "null") {
            throw IOException("AllOrigins retornou conteúdo vazio.")
        }
        return contents
    }

    private fun performCleanGet(
        url: String,
        http: OkHttpClient = client,
    ): String {
        // Intentionally NO custom headers (no Content-Type / Authorization / Accept)
        // to match clean fetch(url) and prevent CORS preflight blocking.
        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw HttpStatusException(
                    code = response.code,
                    message = when (response.code) {
                        401 -> "Acesso não autorizado pelo servidor (HTTP 401)."
                        403 -> "Acesso bloqueado pelo servidor (HTTP 403 / política de acesso)."
                        404 -> "Recurso não encontrado neste addon (HTTP 404)."
                        429 -> "Muitas requisições ao addon. Aguarde alguns segundos."
                        in 500..599 -> "O servidor do addon está instável no momento (HTTP ${response.code})."
                        else -> "Falha ao consultar addon (HTTP ${response.code})."
                    },
                )
            }
            val text = response.body?.string().orEmpty()
            if (text.isBlank()) {
                throw IOException("Resposta vazia recebida do addon.")
            }
            return text
        }
    }

    suspend fun smartFetchJson(
        targetUrl: String,
        ttlMs: Long = 0L,
    ): SmartFetchResult = withContext(Dispatchers.IO) {
        val cleanUrl = collapseDuplicateSlashes(targetUrl.trim())
        if (ttlMs > 0L) {
            getCachedResponse(cleanUrl, ttlMs)?.let {
                return@withContext SmartFetchResult(body = it, routeUsed = "Cache")
            }
        }

        val encodedUrl = URLEncoder.encode(cleanUrl, "UTF-8")
        val attempts = buildList {
            // 1º: Direto (sem cabeçalhos extras)
            add("Direto" to { performCleanGet(cleanUrl, client) })
            // Se o usuário definiu manualmente um proxy customizado diferente dos padrões
            val customPrefix = corsProxyPrefix.trim()
            if (useCorsProxy &&
                customPrefix.isNotEmpty() &&
                (customPrefix.startsWith("https://", ignoreCase = true) || customPrefix.startsWith("http://", ignoreCase = true)) &&
                !customPrefix.contains("corsproxy.io", ignoreCase = true) &&
                !customPrefix.contains("allorigins.win", ignoreCase = true)
            ) {
                add("Proxy Customizado" to { performCleanGet("$customPrefix$encodedUrl", proxyClient) })
            }
            // 2º: Proxy 1 (corsproxy.io) - timeout curto de fallback
            add("Proxy 1 (corsproxy.io)" to { performCleanGet("https://corsproxy.io/?$encodedUrl", proxyClient) })
            // 3º: Proxy 2 (api.allorigins.win/get?url=... com JSON.parse(data.contents))
            add("Proxy 2 (allorigins.win)" to {
                val wrapped = performCleanGet("https://api.allorigins.win/get?url=$encodedUrl", proxyClient)
                parseAllOriginsPayload(wrapped)
            })
        }

        var lastError: Exception? = null
        for ((label, call) in attempts) {
            try {
                val body = call()
                // Validate that the payload is actually JSON before accepting the fallback
                val trimmed = body.trim()
                if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
                    throw IOException("Resposta recebida via $label não é JSON válido.")
                }
                if (ttlMs > 0L) {
                    putCachedResponse(cleanUrl, trimmed)
                }
                return@withContext SmartFetchResult(body = trimmed, routeUsed = label)
            } catch (e: HttpStatusException) {
                lastError = e
                // Server already answered authoritatively with 400/401/404/410; don't stall on public proxies
                if (label == "Direto" && e.code in FAST_FAIL_HTTP_CODES) {
                    throw e
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Falha ao carregar JSON de $cleanUrl")
    }

    fun normalizeManifestUrl(rawInput: String): String {
        var trimmed = rawInput.trim()
        if (trimmed.startsWith("stremio://", ignoreCase = true)) {
            trimmed = "https://" + trimmed.substring("stremio://".length)
        }
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            throw IllegalArgumentException(
                "Informe uma URL válida começando com https:// ou http://"
            )
        }
        val cleanNoFragment = collapseDuplicateSlashes(trimmed.substringBefore("#"))
        val pathPart = cleanNoFragment.substringBefore("?")
        val queryPart = cleanNoFragment.substringAfter("?", "")
        return if (pathPart.endsWith("/manifest.json", ignoreCase = true)) {
            if (queryPart.isNotEmpty()) "$pathPart?$queryPart" else pathPart
        } else {
            val base = pathPart.trimEnd('/')
            if (queryPart.isNotEmpty()) "$base/manifest.json?$queryPart" else "$base/manifest.json"
        }
    }

    fun extractBaseUrl(manifestUrl: String): String {
        val noFragment = collapseDuplicateSlashes(manifestUrl.trim().substringBefore("#"))
        val noQuery = noFragment.substringBefore("?")
        return if (noQuery.endsWith("/manifest.json", ignoreCase = true)) {
            noQuery.substring(0, noQuery.length - "/manifest.json".length).trimEnd('/')
        } else {
            noQuery.replace(MANIFEST_SUFFIX_REGEX, "").trimEnd('/')
        }
    }

    suspend fun fetchManifest(
        rawManifestUrl: String,
        bypassCache: Boolean = false,
    ): Result<Pair<String, AddonManifest>> =
        withContext(Dispatchers.IO) {
            try {
                val normalizedUrl = normalizeManifestUrl(rawManifestUrl)
                val res = smartFetchJson(
                    targetUrl = normalizedUrl,
                    ttlMs = if (bypassCache) 0L else TTL_MANIFEST_MS,
                )
                val json = JSONObject(res.body)
                val manifest = parseManifest(json)
                Result.success(normalizedUrl to manifest)
            } catch (e: IllegalArgumentException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(IOException(friendlyErrorMessage(e), e))
            }
        }

    suspend fun testAddonConnection(
        rawManifestUrl: String,
    ): com.example.data.model.AddonConnectionTestState = withContext(Dispatchers.IO) {
        val baseUrlFallback = runCatching { extractBaseUrl(normalizeManifestUrl(rawManifestUrl)) }
            .getOrElse { rawManifestUrl.trim() }
        try {
            val normalizedUrl = normalizeManifestUrl(rawManifestUrl)
            val baseUrl = extractBaseUrl(normalizedUrl)
            val manifestFetch = smartFetchJson(targetUrl = normalizedUrl, ttlMs = 0L)
            val manifest = parseManifest(JSONObject(manifestFetch.body))
            val catalogCount = manifest.catalogs.size
            val supportsStreams = manifest.hasResource("stream")

            var streamCount = 0
            var probeNote = ""
            if (supportsStreams) {
                val probeType = if (manifest.types.any { it.equals("movie", true) } || manifest.types.isEmpty()) {
                    "movie"
                } else {
                    manifest.types.first()
                }
                val probeUrl = buildRouteUrl(baseUrl, "stream", probeType, "tt0133093")
                runCatching {
                    val streamRes = smartFetchJson(targetUrl = probeUrl, ttlMs = 0L)
                    val arr = JSONObject(streamRes.body).optJSONArray("streams")
                    streamCount = arr?.length() ?: 0
                }.onFailure { err ->
                    probeNote = " • Teste de stream falhou: ${err.message ?: "sem resposta"}"
                }
            }

            com.example.data.model.AddonConnectionTestState(
                isTesting = false,
                success = true,
                baseUrl = baseUrl,
                routeUsed = manifestFetch.routeUsed,
                catalogCount = catalogCount,
                streamCount = streamCount,
                supportsStreams = supportsStreams,
                message = buildString {
                    append("${manifest.name} v${manifest.version} online via ${manifestFetch.routeUsed}")
                    append(" • $catalogCount catálogo(s)")
                    if (supportsStreams) {
                        append(" • $streamCount fonte(s) no teste")
                    }
                    append(probeNote)
                },
            )
        } catch (e: Exception) {
            com.example.data.model.AddonConnectionTestState(
                isTesting = false,
                success = false,
                baseUrl = baseUrlFallback,
                message = friendlyErrorMessage(e),
            )
        }
    }

    suspend fun fetchCatalog(
        baseUrl: String,
        type: String,
        catalogId: String,
        searchQuery: String? = null,
        genre: String? = null,
        skip: Int = 0,
        sourceAddonName: String? = null,
        bypassCache: Boolean = false,
    ): Result<List<MetaItem>> = withContext(Dispatchers.IO) {
        try {
            val extra = buildList {
                if (!searchQuery.isNullOrBlank()) {
                    add("search=${encodeSegment(searchQuery.trim())}")
                }
                if (!genre.isNullOrBlank()) {
                    add("genre=${encodeSegment(genre.trim())}")
                }
                if (skip > 0 && searchQuery.isNullOrBlank()) {
                    add("skip=$skip")
                }
            }.joinToString("&").ifBlank { null }
            val url = buildRouteUrl(
                baseUrl = baseUrl,
                resource = "catalog",
                type = type,
                id = catalogId,
                extraSegment = extra,
            )
            val body = smartFetchJson(
                targetUrl = url,
                ttlMs = if (bypassCache) 0L else TTL_CATALOG_MS,
            ).body
            val json = JSONObject(body)
            val metas = json.optJSONArray("metas") ?: JSONArray()
            val items = ArrayList<MetaItem>(metas.length())
            for (i in 0 until metas.length()) {
                val obj = metas.optJSONObject(i) ?: continue
                parseMetaItem(obj, fallbackType = type, sourceAddonName = sourceAddonName)
                    ?.let(items::add)
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(IOException(friendlyErrorMessage(e), e))
        }
    }

    suspend fun fetchMeta(
        baseUrl: String,
        type: String,
        id: String,
        sourceAddonName: String? = null,
        bypassCache: Boolean = false,
    ): Result<MetaItem> = withContext(Dispatchers.IO) {
        try {
            val url = buildRouteUrl(baseUrl = baseUrl, resource = "meta", type = type, id = id)
            val body = smartFetchJson(
                targetUrl = url,
                ttlMs = if (bypassCache) 0L else TTL_META_MS,
            ).body
            val json = JSONObject(body)
            val metaObj = json.optJSONObject("meta")
                ?: throw IOException("O addon não retornou detalhes válidos para este título.")
            val parsed = parseMetaItem(metaObj, fallbackType = type, sourceAddonName = sourceAddonName)
                ?: throw IOException("Metadados incompletos recebidos do addon.")
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(IOException(friendlyErrorMessage(e), e))
        }
    }

    suspend fun fetchStreams(
        baseUrl: String,
        type: String,
        id: String,
        addonName: String,
    ): Result<List<ResolvedStream>> = withContext(Dispatchers.IO) {
        try {
            val url = buildRouteUrl(baseUrl = baseUrl, resource = "stream", type = type, id = id)
            val body = smartFetchJson(targetUrl = url, ttlMs = 0L).body
            val json = JSONObject(body)
            val streamsArr = json.optJSONArray("streams") ?: JSONArray()
            val result = buildList {
                for (i in 0 until streamsArr.length()) {
                    val obj = streamsArr.optJSONObject(i) ?: continue
                    parseStream(obj, addonName = addonName, index = i)?.let(::add)
                }
            }
            Result.success(result)
        } catch (e: HttpStatusException) {
            if (e.code == 404) {
                Result.success(emptyList())
            } else {
                Result.failure(IOException(friendlyErrorMessage(e), e))
            }
        } catch (e: Exception) {
            Result.failure(IOException(friendlyErrorMessage(e), e))
        }
    }

    suspend fun fetchSubtitles(
        baseUrl: String,
        type: String,
        id: String,
        addonName: String,
    ): Result<List<SubtitleTrack>> = withContext(Dispatchers.IO) {
        try {
            val url = buildRouteUrl(baseUrl = baseUrl, resource = "subtitles", type = type, id = id)
            val body = smartFetchJson(targetUrl = url, ttlMs = 0L).body
            val json = JSONObject(body)
            val subsArr = json.optJSONArray("subtitles") ?: JSONArray()
            val result = buildList {
                for (i in 0 until subsArr.length()) {
                    val obj = subsArr.optJSONObject(i) ?: continue
                    val subUrl = obj.optNonBlankString("url")?.takeIf { isHttpUrl(it) } ?: continue
                    val lang = obj.optNonBlankString("lang") ?: "und"
                    val subId = obj.optNonBlankString("id") ?: "$addonName-$i"
                    add(
                        SubtitleTrack(
                            id = "$addonName:$subId",
                            addonName = addonName,
                            url = subUrl,
                            lang = lang,
                            displayLang = formatLanguageLabel(lang),
                        )
                    )
                }
            }
            Result.success(result)
        } catch (e: HttpStatusException) {
            if (e.code == 404) {
                Result.success(emptyList())
            } else {
                Result.failure(IOException(friendlyErrorMessage(e), e))
            }
        } catch (e: Exception) {
            Result.failure(IOException(friendlyErrorMessage(e), e))
        }
    }

    fun parseManifest(json: JSONObject): AddonManifest {
        val id = json.optNonBlankString("id").orEmpty()
        val name = json.optNonBlankString("name").orEmpty()
        val version = json.optNonBlankString("version").orEmpty()
        val resourcesRaw = json.optJSONArray("resources")
        if (id.isEmpty() || name.isEmpty() || version.isEmpty() || resourcesRaw == null) {
            throw IllegalArgumentException(
                "Manifesto inválido: os campos obrigatórios id, name, version e resources devem estar presentes."
            )
        }
        val types = json.optJSONArray("types").toStringList()
        val idPrefixes = json.optJSONArray("idPrefixes").toStringList()

        val resourcesArr = resourcesRaw
        val resources = buildList {
            for (i in 0 until resourcesArr.length()) {
                val item = resourcesArr.opt(i)
                when (item) {
                    is String -> if (item.isNotBlank()) {
                        add(ResourceDescriptor(name = item.trim()))
                    }
                    is JSONObject -> {
                        val resName = item.optString("name").trim()
                        if (resName.isNotEmpty()) {
                            add(
                                ResourceDescriptor(
                                    name = resName,
                                    types = item.optJSONArray("types").toStringList(),
                                    idPrefixes = item.optJSONArray("idPrefixes").toStringList(),
                                )
                            )
                        }
                    }
                }
            }
        }
        if (resources.isEmpty()) {
            throw IllegalArgumentException(
                "Manifesto inválido: o campo resources precisa conter pelo menos um recurso válido (catalog, meta, stream ou subtitles)."
            )
        }

        val catalogsArr = json.optJSONArray("catalogs") ?: JSONArray()
        val catalogs = buildList {
            for (i in 0 until catalogsArr.length()) {
                val obj = catalogsArr.optJSONObject(i) ?: continue
                val catType = obj.optString("type").trim()
                val catId = obj.optString("id").trim()
                val catName = obj.optString("name").trim().ifEmpty { catId }
                if (catType.isEmpty() || catId.isEmpty()) continue
                val extraArr = obj.optJSONArray("extra") ?: JSONArray()
                val extras = buildList {
                    for (j in 0 until extraArr.length()) {
                        val exObj = extraArr.optJSONObject(j) ?: continue
                        val exName = exObj.optString("name").trim()
                        if (exName.isNotEmpty()) {
                            add(
                                ExtraDescriptor(
                                    name = exName,
                                    isRequired = exObj.optBoolean("isRequired", false),
                                )
                            )
                        }
                    }
                }
                val extraSupported = obj.optJSONArray("extraSupported").toStringList()
                val extraRequired = obj.optJSONArray("extraRequired").toStringList()
                val mergedExtras = extras.toMutableList()
                for (sup in extraSupported) {
                    if (mergedExtras.none { it.name.equals(sup, ignoreCase = true) }) {
                        mergedExtras.add(
                            ExtraDescriptor(
                                name = sup,
                                isRequired = extraRequired.any { it.equals(sup, ignoreCase = true) },
                            )
                        )
                    }
                }
                add(
                    CatalogDescriptor(
                        type = catType,
                        id = catId,
                        name = catName,
                        extra = mergedExtras,
                    )
                )
            }
        }

        return AddonManifest(
            id = id,
            name = name,
            version = version,
            description = json.optNonBlankString("description").orEmpty(),
            logo = json.optNonBlankString("logo")?.takeIf { isHttpUrl(it) },
            types = types,
            resources = resources,
            catalogs = catalogs,
            idPrefixes = idPrefixes,
        )
    }

    private fun parseMetaItem(
        obj: JSONObject,
        fallbackType: String,
        sourceAddonName: String?,
    ): MetaItem? {
        val id = obj.optString("id").trim()
            .ifEmpty { obj.optString("imdb_id").trim() }
            .ifEmpty { obj.optString("imdbId").trim() }
        val name = obj.optString("name").trim()
        if (id.isEmpty() || name.isEmpty()) return null
        val type = obj.optString("type").trim().ifEmpty { fallbackType }

        val videosArr = obj.optJSONArray("videos") ?: JSONArray()
        val seenVideoKeys = HashSet<String>(videosArr.length())
        val videos = ArrayList<VideoEpisode>(videosArr.length()).apply {
            for (i in 0 until videosArr.length()) {
                val v = videosArr.optJSONObject(i) ?: continue
                val vid = v.optNonBlankString("id").orEmpty()
                val season = when {
                    v.has("season") && !v.isNull("season") -> v.optInt("season", 0)
                    else -> 0
                }
                val episode = when {
                    v.has("episode") && !v.isNull("episode") -> v.optInt("episode", i + 1)
                    v.has("number") && !v.isNull("number") -> v.optInt("number", i + 1)
                    else -> i + 1
                }
                val resolvedVid = vid.ifEmpty { "$id:$season:$episode" }
                if (!seenVideoKeys.add("$season:$episode:$resolvedVid")) continue
                val vTitle = v.optNonBlankString("title")
                    ?: v.optNonBlankString("name")
                    ?: "Ep $episode"
                add(
                    VideoEpisode(
                        id = resolvedVid,
                        title = vTitle,
                        season = season,
                        episode = episode,
                        released = v.optNonBlankString("released"),
                        thumbnail = v.optNonBlankString("thumbnail")?.takeIf { isHttpUrl(it) },
                        overview = v.optNonBlankString("overview")
                            ?: v.optNonBlankString("description"),
                    )
                )
            }
            sortWith(compareBy<VideoEpisode> { it.season }.thenBy { it.episode })
        }

        val genres = obj.optJSONArray("genres").toStringList()
            .ifEmpty { obj.optJSONArray("genre").toStringList() }
        val cast = obj.optJSONArray("cast").toStringList()
        val director = when (val rawDir = obj.opt("director")) {
            is JSONArray -> rawDir.toStringList()
            is String -> rawDir.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            else -> emptyList()
        }

        val releaseInfo = when (val raw = obj.opt("releaseInfo")) {
            is String -> raw.trim()
            is Number -> raw.toString()
            else -> obj.optNonBlankString("year").orEmpty()
        }.takeIf { it.isNotEmpty() && it != "null" }

        val imdbRating = when (val raw = obj.opt("imdbRating")) {
            is String -> raw.trim()
            is Number -> raw.toDouble().takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.1f", it) }.orEmpty()
            else -> ""
        }.takeIf { it.isNotEmpty() && it != "null" }

        val seenTrailers = HashSet<String>()
        val trailers = buildList {
            val trailersArr = obj.optJSONArray("trailers")
            if (trailersArr != null) {
                for (i in 0 until trailersArr.length()) {
                    val t = trailersArr.optJSONObject(i) ?: continue
                    val source = t.optNonBlankString("source") ?: continue
                    if (!seenTrailers.add(source)) continue
                    val tType = t.optNonBlankString("type") ?: "Trailer"
                    add(TrailerInfo(source = source, type = tType, title = t.optNonBlankString("name")))
                }
            }
            val streamsArr = obj.optJSONArray("trailerStreams")
            if (streamsArr != null) {
                for (i in 0 until streamsArr.length()) {
                    val ts = streamsArr.optJSONObject(i) ?: continue
                    val ytId = ts.optNonBlankString("ytId") ?: continue
                    if (!seenTrailers.add(ytId)) continue
                    add(
                        TrailerInfo(
                            source = ytId,
                            type = "Trailer",
                            title = ts.optNonBlankString("title"),
                        )
                    )
                }
            }
        }

        return MetaItem(
            id = id,
            type = type,
            name = name,
            poster = obj.optNonBlankString("poster")?.takeIf { isHttpUrl(it) },
            background = obj.optNonBlankString("background")?.takeIf { isHttpUrl(it) },
            logo = obj.optNonBlankString("logo")?.takeIf { isHttpUrl(it) },
            description = obj.optNonBlankString("description"),
            releaseInfo = releaseInfo,
            imdbRating = imdbRating,
            genres = genres,
            cast = cast,
            director = director,
            runtime = obj.optNonBlankString("runtime"),
            country = obj.optNonBlankString("country"),
            videos = videos,
            trailers = trailers,
            sourceAddonName = sourceAddonName,
        )
    }

    fun parseStream(obj: JSONObject, addonName: String, index: Int): ResolvedStream? {
        val rawUrlField = obj.optNonBlankString("url")
        val rawExternalField = obj.optNonBlankString("externalUrl")
        val rawUrl = rawUrlField?.takeIf { isHttpUrl(it) }
        val magnetFromUrl = rawUrlField?.takeIf { it.startsWith("magnet:", ignoreCase = true) }
        val magnetFromExternal = rawExternalField?.takeIf { it.startsWith("magnet:", ignoreCase = true) }
        val magnetFromField = obj.optNonBlankString("magnetUri")?.takeIf { it.startsWith("magnet:", ignoreCase = true) }
            ?: obj.optNonBlankString("magnet")?.takeIf { it.startsWith("magnet:", ignoreCase = true) }
        val externalUrl = rawExternalField?.takeUnless { it.startsWith("magnet:", ignoreCase = true) }
        val infoHash = obj.optNonBlankString("infoHash")
        val magnetUri = magnetFromUrl ?: magnetFromExternal ?: magnetFromField

        if (rawUrl == null && externalUrl == null && infoHash == null && magnetUri == null) return null

        val fileIdx = if (obj.has("fileIdx") && !obj.isNull("fileIdx")) {
            obj.optInt("fileIdx", -1).takeIf { it >= 0 }
        } else {
            null
        }

        val sourcesArr = obj.optJSONArray("sources")
        val trackers = if (sourcesArr != null) {
            buildList {
                for (i in 0 until sourcesArr.length()) {
                    val src = sourcesArr.optString(i).trim()
                    if (src.startsWith("tracker:", ignoreCase = true)) {
                        val tr = src.substring("tracker:".length).trim()
                        if (tr.isNotEmpty()) add(tr)
                    }
                }
            }.distinct()
        } else {
            emptyList()
        }

        val requestHeaders = linkedMapOf<String, String>()
        val topHeaders = obj.optJSONObject("headers")
        if (topHeaders != null) {
            topHeaders.keys().forEach { key ->
                val value = topHeaders.optString(key).trim()
                if (key.isNotBlank() && value.isNotEmpty() && value != "null") {
                    requestHeaders[key.trim()] = value
                }
            }
        }
        val proxyRequestHeaders = obj.optJSONObject("behaviorHints")
            ?.optJSONObject("proxyHeaders")
            ?.optJSONObject("request")
        if (proxyRequestHeaders != null) {
            proxyRequestHeaders.keys().forEach { key ->
                val value = proxyRequestHeaders.optString(key).trim()
                if (key.isNotBlank() && value.isNotEmpty() && value != "null") {
                    requestHeaders[key.trim()] = value
                }
            }
        }

        val name = obj.optNonBlankString("name") ?: addonName
        val title = obj.optNonBlankString("title")
            ?: obj.optNonBlankString("description")
            ?: when {
                rawUrl != null -> rawUrl.substringAfterLast('/').substringBefore('?').ifEmpty { "Stream direto" }
                infoHash != null || magnetUri != null -> "Fonte via Torrent / Magnet"
                else -> "Abrir fonte externa"
            }

        val kind = when {
            rawUrl != null && rawUrl.contains(".m3u8", ignoreCase = true) -> StreamKind.HLS
            rawUrl != null && rawUrl.contains(".mp4", ignoreCase = true) -> StreamKind.MP4
            rawUrl != null -> StreamKind.DIRECT
            infoHash != null || magnetUri != null -> StreamKind.TORRENT
            else -> StreamKind.EXTERNAL
        }

        val isDirectPlayable = rawUrl != null

        return ResolvedStream(
            id = "$addonName-$index-${rawUrl ?: externalUrl ?: magnetUri ?: infoHash}",
            addonName = addonName,
            name = name,
            title = title,
            url = rawUrl,
            externalUrl = externalUrl,
            infoHash = infoHash,
            kind = kind,
            isDirectPlayable = isDirectPlayable,
            fileIdx = fileIdx,
            trackers = trackers,
            magnetUri = magnetUri,
            requestHeaders = requestHeaders,
        )
    }

    private fun JSONObject.optNonBlankString(key: String): String? {
        if (isNull(key)) return null
        val value = optString(key).trim()
        return value.takeIf { it.isNotEmpty() && it != "null" }
    }

    private fun isHttpUrl(url: String): Boolean =
        url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val value = optString(i).trim()
                if (value.isNotEmpty() && value != "null") add(value)
            }
        }
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun friendlyErrorMessage(e: Exception): String = when (e) {
        is UnknownHostException ->
            "Não foi possível conectar ao servidor do addon. Verifique a URL ou sua conexão com a internet."
        is SocketTimeoutException ->
            "O servidor do addon demorou demais para responder. Tente novamente."
        is org.json.JSONException ->
            "O endereço não retornou um arquivo JSON válido do protocolo Stremio."
        is IOException ->
            e.message ?: "Erro de comunicação com o addon. Ele pode estar bloqueando requisições externas."
        else ->
            "Erro inesperado ao acessar o addon: ${e.message ?: "falha desconhecida"}."
    }

    companion object {
        private val FAST_FAIL_HTTP_CODES = setOf(400, 401, 404, 410)
        private val MANIFEST_SUFFIX_REGEX = Regex("/manifest\\.json$", RegexOption.IGNORE_CASE)
        private const val TTL_MANIFEST_MS = 15 * 60 * 1000L
        private const val TTL_META_MS = 10 * 60 * 1000L
        private const val TTL_CATALOG_MS = 3 * 60 * 1000L

        fun formatLanguageLabel(code: String): String {
            return when (code.lowercase().trim()) {
                "pob", "pt-br", "pt_br" -> "Português (BR)"
                "por", "pt", "pt-pt", "pt_pt" -> "Português"
                "eng", "en", "en-us" -> "Inglês"
                "spa", "es" -> "Espanhol"
                "fra", "fre", "fr" -> "Francês"
                "ita", "it" -> "Italiano"
                "deu", "ger", "de" -> "Alemão"
                "jpn", "ja" -> "Japonês"
                "kor", "ko" -> "Coreano"
                "rus", "ru" -> "Russo"
                "zho", "chi", "zh" -> "Chinês"
                "ara", "ar" -> "Árabe"
                "nld", "dut", "nl" -> "Holandês"
                "pol", "pl" -> "Polonês"
                "tur", "tr" -> "Turco"
                else -> code.uppercase()
            }
        }

        fun formatCatalogTitle(
            rawName: String,
            type: String,
            language: AppLanguage = AppLanguage.PT_BR,
        ): String {
            val typeLabel = when (language) {
                AppLanguage.EN -> when (type.lowercase()) {
                    "movie" -> "Movies"
                    "series" -> "Series"
                    "tv" -> "TV"
                    "channel" -> "Channels"
                    else -> type.replaceFirstChar { it.uppercase() }
                }
                AppLanguage.ES -> when (type.lowercase()) {
                    "movie" -> "Películas"
                    "series" -> "Series"
                    "tv" -> "TV"
                    "channel" -> "Canales"
                    else -> type.replaceFirstChar { it.uppercase() }
                }
                AppLanguage.PT_BR -> when (type.lowercase()) {
                    "movie" -> "Filmes"
                    "series" -> "Séries"
                    "tv" -> "TV"
                    "channel" -> "Canais"
                    else -> type.replaceFirstChar { it.uppercase() }
                }
            }
            val translatedName = when (language) {
                AppLanguage.EN -> when (rawName.lowercase()) {
                    "popular", "top" -> "Popular"
                    "featured" -> "Featured"
                    "new" -> "New"
                    "year" -> "By Year"
                    "imdb rating" -> "Top Rated"
                    "last videos" -> "Recent"
                    else -> rawName
                }
                AppLanguage.ES -> when (rawName.lowercase()) {
                    "popular", "top" -> "Populares"
                    "featured" -> "Destacados"
                    "new" -> "Estrenos"
                    "year" -> "Por Año"
                    "imdb rating" -> "Mejor Valoradas"
                    "last videos" -> "Recientes"
                    else -> rawName
                }
                AppLanguage.PT_BR -> when (rawName.lowercase()) {
                    "popular", "top" -> "Populares"
                    "featured" -> "Em Destaque"
                    "new" -> "Lançamentos"
                    "year" -> "Por Ano"
                    "imdb rating" -> "Mais Avaliados"
                    "last videos" -> "Recentes"
                    else -> rawName
                }
            }
            return "$translatedName - $typeLabel"
        }
    }

    suspend fun checkGitHubUpdate(
        repoUrlOrSlug: String,
        currentVersionName: String,
    ): com.example.data.model.GitHubUpdateState = withContext(Dispatchers.IO) {
        try {
            val rawInput = repoUrlOrSlug.trim()
            if (rawInput.isEmpty()) {
                return@withContext com.example.data.model.GitHubUpdateState.Error(
                    "Cole o link Raw do arquivo versao.json no GitHub."
                )
            }

            if (isHttpUrl(rawInput) || rawInput.endsWith(".json", ignoreCase = true)) {
                val baseJsonUrl = if (isHttpUrl(rawInput)) rawInput else "https://$rawInput"
                val separator = if (baseJsonUrl.contains("?")) "&" else "?"
                val noCacheUrl = "${baseJsonUrl}${separator}t=${System.currentTimeMillis()}"
                val req = Request.Builder()
                    .url(noCacheUrl)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
                    .header("Accept", "application/json")
                    .header("User-Agent", "CineStream-Android/$currentVersionName")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext com.example.data.model.GitHubUpdateState.Error(
                            "Não foi possível verificar atualização (HTTP ${resp.code})."
                        )
                    }
                    val body = resp.body?.string().orEmpty()
                    return@withContext parseVersionJsonResponse(
                        body = body,
                        sourceUrl = baseJsonUrl,
                        currentVersionName = currentVersionName,
                    )
                }
            }

            val cleaned = rawInput
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .trim('/')
            if (!cleaned.contains("/")) {
                return@withContext com.example.data.model.GitHubUpdateState.Error(
                    "Informe um link Raw do versao.json ou usuario/repositorio válido."
                )
            }
            val apiUrl = "https://api.github.com/repos/$cleaned/releases/latest?t=${System.currentTimeMillis()}"
            val req = Request.Builder()
                .url(apiUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CineStream-Android/$currentVersionName")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@withContext com.example.data.model.GitHubUpdateState.UpToDate(
                        versionName = currentVersionName,
                        checkedUrl = "https://github.com/$cleaned",
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext com.example.data.model.GitHubUpdateState.Error(
                        "GitHub retornou HTTP ${resp.code}."
                    )
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val tag = json.optString("tag_name").trim().ifEmpty { currentVersionName }
                val htmlUrl = json.optString("html_url").trim().ifEmpty { "https://github.com/$cleaned/releases" }
                val notes = json.optString("body").trim().take(500)
                if (isVersionNewer(tag, currentVersionName)) {
                    com.example.data.model.GitHubUpdateState.UpdateAvailable(
                        currentVersion = currentVersionName,
                        latestVersion = tag,
                        releaseNotes = notes,
                        releaseUrl = htmlUrl,
                    )
                } else {
                    com.example.data.model.GitHubUpdateState.UpToDate(
                        versionName = currentVersionName,
                        checkedUrl = htmlUrl,
                    )
                }
            }
        } catch (e: Exception) {
            com.example.data.model.GitHubUpdateState.Error(friendlyErrorMessage(e))
        }
    }

    fun parseVersionJsonResponse(
        body: String,
        sourceUrl: String,
        currentVersionName: String,
    ): com.example.data.model.GitHubUpdateState {
        val json = JSONObject(body)
        val latest = listOf("version", "latestVersion", "latest_version", "versao", "versionName", "tag_name")
            .firstNotNullOfOrNull { key -> json.optNonBlankString(key) }
            ?: return com.example.data.model.GitHubUpdateState.Error(
                "O JSON de versão não contém o campo 'version'."
            )
        val notes = listOf("notes", "changelog", "releaseNotes", "release_notes", "novidades", "body", "description")
            .firstNotNullOfOrNull { key -> json.optNonBlankString(key) }
            .orEmpty()
        val downloadUrl = listOf("releaseUrl", "release_url", "apkUrl", "apk_url", "downloadUrl", "download_url", "url", "html_url")
            .firstNotNullOfOrNull { key -> json.optNonBlankString(key)?.takeIf { isHttpUrl(it) } }
            ?: deriveGitHubReleasesUrl(sourceUrl)
        return if (isVersionNewer(latest, currentVersionName)) {
            com.example.data.model.GitHubUpdateState.UpdateAvailable(
                currentVersion = currentVersionName,
                latestVersion = latest,
                releaseNotes = notes,
                releaseUrl = downloadUrl,
            )
        } else {
            com.example.data.model.GitHubUpdateState.UpToDate(
                versionName = currentVersionName,
                checkedUrl = downloadUrl,
            )
        }
    }

    private fun deriveGitHubReleasesUrl(rawUrl: String): String {
        val match = Regex("raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/", RegexOption.IGNORE_CASE).find(rawUrl)
        return if (match != null) {
            val owner = match.groupValues[1]
            val repo = match.groupValues[2]
            "https://github.com/$owner/$repo/releases/latest"
        } else {
            com.example.data.model.DEFAULT_GITHUB_RELEASES_LATEST_URL
        }
    }

    fun isVersionNewer(latestVersion: String, currentVersion: String): Boolean {
        fun parseParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
                .substringBefore("-").substringBefore("+")
            if (cleaned.isEmpty()) return emptyList()
            return cleaned.split('.').map { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
        }
        val latestParts = parseParts(latestVersion)
        val currentParts = parseParts(currentVersion)
        if (latestParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}

