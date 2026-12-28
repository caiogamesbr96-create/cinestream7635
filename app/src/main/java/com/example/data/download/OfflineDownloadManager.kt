package com.example.data.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedItem
import com.example.data.model.MetaItem
import com.example.data.model.ResolvedStream
import com.example.data.model.StreamKind
import com.example.data.model.VideoEpisode
import com.example.data.repository.AddonStorageRepository
import com.frostwire.jlibtorrent.AlertListener
import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.SessionParams
import com.frostwire.jlibtorrent.SettingsPack
import com.frostwire.jlibtorrent.TorrentInfo
import com.frostwire.jlibtorrent.alerts.AddTorrentAlert
import com.frostwire.jlibtorrent.alerts.Alert
import com.frostwire.jlibtorrent.alerts.AlertType
import com.frostwire.jlibtorrent.alerts.MetadataReceivedAlert
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    private val context: Context,
    private val storageRepository: AddonStorageRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _downloads = MutableStateFlow<List<DownloadedItem>>(emptyList())
    val downloads: StateFlow<List<DownloadedItem>> = _downloads.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    init {
        scope.launch {
            val saved = storageRepository.loadDownloads()
                .filter { item ->
                    item.status != DownloadStatus.COMPLETED || File(item.localFilePath).exists()
                }
            _downloads.value = saved
        }
    }

    fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun enqueueDownload(
        meta: MetaItem,
        episode: VideoEpisode?,
        stream: ResolvedStream,
        wifiOnly: Boolean,
    ): DownloadedItem? {
        val isHls = stream.kind == StreamKind.HLS ||
            stream.url.orEmpty().contains(".m3u8", ignoreCase = true)
        val isP2p = stream.isP2pPlayable && stream.url.isNullOrBlank()
        val directUrl = stream.url?.takeIf { it.isNotBlank() }
        if (directUrl == null && !isP2p) return null

        val downloadId = DownloadedItem.buildId(meta.type, meta.id, episode?.season, episode?.episode)
        val rootDir = storageRepository.offlineDownloadsRoot()
        val localFile = when {
            isHls -> File(File(rootDir, "hls_$downloadId"), "local.m3u8")
            isP2p -> File(File(rootDir, "p2p_$downloadId"), "video.mp4")
            else -> File(rootDir, "$downloadId.mp4")
        }

        val item = DownloadedItem(
            id = downloadId,
            mediaId = meta.id,
            mediaType = meta.type,
            title = meta.name,
            poster = meta.poster,
            background = meta.background,
            episodeId = episode?.id,
            season = episode?.season,
            episode = episode?.episode,
            episodeTitle = episode?.title,
            streamAddonName = stream.addonName,
            qualityLabel = stream.name,
            localFilePath = localFile.absolutePath,
            sourceUrl = directUrl,
            magnetUri = stream.buildMagnetUri(meta.name),
            infoHash = stream.infoHash,
            fileIdx = stream.fileIdx,
            isHls = isHls,
            status = if (wifiOnly && !isWifiConnected()) DownloadStatus.PAUSED else DownloadStatus.QUEUED,
            errorMessage = if (wifiOnly && !isWifiConnected()) {
                "Aguardando Wi-Fi (configurado em Rede)"
            } else null,
        )

        upsertItem(item)
        if (item.status == DownloadStatus.QUEUED) {
            launchJob(item, wifiOnly)
        }
        return item
    }

    fun pauseDownload(downloadId: String) {
        activeJobs.remove(downloadId)?.cancel()
        updateItem(downloadId) {
            if (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED) {
                it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L)
            } else it
        }
    }

    fun resumeDownload(downloadId: String, wifiOnly: Boolean) {
        val current = _downloads.value.firstOrNull { it.id == downloadId } ?: return
        if (wifiOnly && !isWifiConnected()) {
            updateItem(downloadId) {
                it.copy(
                    status = DownloadStatus.PAUSED,
                    errorMessage = "Conecte-se ao Wi-Fi ou desative 'Baixar Apenas no Wi-Fi'.",
                )
            }
            return
        }
        val queued = current.copy(status = DownloadStatus.QUEUED, errorMessage = null)
        upsertItem(queued)
        launchJob(queued, wifiOnly)
    }

    fun deleteDownload(downloadId: String) {
        activeJobs.remove(downloadId)?.cancel()
        val existing = _downloads.value.firstOrNull { it.id == downloadId }
        if (existing != null) {
            val file = File(existing.localFilePath)
            if (existing.isHls || existing.localFilePath.contains("p2p_")) {
                file.parentFile?.deleteRecursively()
            } else {
                file.delete()
            }
        }
        _downloads.update { list -> list.filterNot { it.id == downloadId } }
        persistSnapshot()
    }

    private fun launchJob(item: DownloadedItem, wifiOnly: Boolean) {
        activeJobs[item.id]?.cancel()
        val job = scope.launch {
            try {
                if (wifiOnly && !isWifiConnected()) {
                    updateItem(item.id) {
                        it.copy(
                            status = DownloadStatus.PAUSED,
                            errorMessage = "Aguardando conexão Wi-Fi...",
                        )
                    }
                    return@launch
                }

                updateItem(item.id) {
                    it.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null)
                }

                val url = item.sourceUrl
                when {
                    url != null && item.isHls -> downloadHlsPlaylist(item, url, wifiOnly)
                    url != null -> downloadDirectFile(item, url, wifiOnly)
                    !item.magnetUri.isNullOrBlank() || !item.infoHash.isNullOrBlank() ->
                        downloadP2pFile(item, wifiOnly)
                    else -> {
                        updateItem(item.id) {
                            it.copy(status = DownloadStatus.FAILED, errorMessage = "Fonte indisponível para download.")
                        }
                    }
                }
            } catch (_: CancellationException) {
                // Paused or cancelled cleanly
            } catch (t: Throwable) {
                updateItem(item.id) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        speedBytesPerSec = 0L,
                        errorMessage = t.message ?: "Falha durante o download.",
                    )
                }
            }
        }
        activeJobs[item.id] = job
    }

    private fun downloadDirectFile(item: DownloadedItem, url: String, wifiOnly: Boolean) {
        val outFile = File(item.localFilePath)
        outFile.parentFile?.mkdirs()
        val existingBytes = if (outFile.exists()) outFile.length() else 0L

        val reqBuilder = Request.Builder().url(url)
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        downloadClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} ao baixar vídeo.")
            }
            val body = resp.body ?: throw IllegalStateException("Resposta vazia do servidor.")
            val isPartial = resp.code == 206
            val append = isPartial && existingBytes > 0L
            val contentLen = body.contentLength().coerceAtLeast(0L)
            val totalExpected = if (append && contentLen > 0L) existingBytes + contentLen else contentLen

            var written = if (append) existingBytes else 0L
            var lastTickMs = System.currentTimeMillis()
            var bytesSinceTick = 0L

            FileOutputStream(outFile, append).use { fos ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        if (wifiOnly && !isWifiConnected()) {
                            updateItem(item.id) {
                                it.copy(
                                    status = DownloadStatus.PAUSED,
                                    downloadedBytes = written,
                                    totalBytes = totalExpected,
                                    speedBytesPerSec = 0L,
                                    errorMessage = "Pausado: Wi-Fi desconectado.",
                                )
                            }
                            return
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        fos.write(buffer, 0, read)
                        written += read
                        bytesSinceTick += read

                        val now = System.currentTimeMillis()
                        val elapsed = now - lastTickMs
                        if (elapsed >= 450L) {
                            val speed = (bytesSinceTick * 1000L) / elapsed.coerceAtLeast(1L)
                            updateItem(item.id, persist = false) {
                                it.copy(
                                    status = DownloadStatus.DOWNLOADING,
                                    downloadedBytes = written,
                                    totalBytes = totalExpected.coerceAtLeast(written),
                                    speedBytesPerSec = speed,
                                )
                            }
                            lastTickMs = now
                            bytesSinceTick = 0L
                        }
                    }
                    fos.flush()
                }
            }

            updateItem(item.id) {
                it.copy(
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = outFile.length(),
                    totalBytes = outFile.length(),
                    speedBytesPerSec = 0L,
                    errorMessage = null,
                )
            }
        }
    }

    private fun downloadHlsPlaylist(item: DownloadedItem, playlistUrl: String, wifiOnly: Boolean) {
        val localPlaylist = File(item.localFilePath)
        val folder = localPlaylist.parentFile ?: throw IllegalStateException("Pasta inválida.")
        folder.mkdirs()

        val initialText = fetchText(playlistUrl)
        val resolvedMediaUrl = if (initialText.contains("#EXT-X-STREAM-INF")) {
            val variantRel = initialText.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: throw IllegalStateException("Playlist HLS sem streams.")
            resolveRelativeUrl(playlistUrl, variantRel)
        } else {
            playlistUrl
        }

        val mediaText = if (resolvedMediaUrl == playlistUrl) initialText else fetchText(resolvedMediaUrl)
        val lines = mediaText.lines()
        val segmentLines = lines.mapIndexedNotNull { idx, line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) idx to trimmed else null
        }
        if (segmentLines.isEmpty()) {
            throw IllegalStateException("Nenhum segmento HLS encontrado para download.")
        }

        val rewrittenLines = lines.toMutableList()
        var totalDownloaded = 0L
        val totalSegs = segmentLines.size

        segmentLines.forEachIndexed { segIdx, (lineIdx, rawSeg) ->
            if (wifiOnly && !isWifiConnected()) {
                updateItem(item.id) {
                    it.copy(
                        status = DownloadStatus.PAUSED,
                        downloadedBytes = totalDownloaded,
                        speedBytesPerSec = 0L,
                        errorMessage = "Pausado: Wi-Fi desconectado.",
                    )
                }
                return
            }
            val segUrl = resolveRelativeUrl(resolvedMediaUrl, rawSeg)
            val ext = rawSeg.substringBefore('?').substringAfterLast('.', "ts")
            val localSegFile = File(folder, "seg_$segIdx.$ext")
            if (!localSegFile.exists() || localSegFile.length() == 0L) {
                downloadClient.newCall(Request.Builder().url(segUrl).build()).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro HTTP ${resp.code} no segmento $segIdx")
                    val bytes = resp.body?.bytes() ?: ByteArray(0)
                    localSegFile.writeBytes(bytes)
                }
            }
            totalDownloaded += localSegFile.length()
            rewrittenLines[lineIdx] = localSegFile.name
            val estTotal = if (segIdx > 0) (totalDownloaded * totalSegs) / (segIdx + 1) else totalDownloaded * totalSegs
            updateItem(item.id, persist = false) {
                it.copy(
                    status = DownloadStatus.DOWNLOADING,
                    downloadedBytes = totalDownloaded,
                    totalBytes = estTotal.coerceAtLeast(totalDownloaded),
                )
            }
        }

        localPlaylist.writeText(rewrittenLines.joinToString("\n"))
        updateItem(item.id) {
            it.copy(
                status = DownloadStatus.COMPLETED,
                downloadedBytes = totalDownloaded,
                totalBytes = totalDownloaded,
                speedBytesPerSec = 0L,
                errorMessage = null,
            )
        }
    }

    private suspend fun downloadP2pFile(item: DownloadedItem, wifiOnly: Boolean) {
        val magnet = item.magnetUri ?: "magnet:?xt=urn:btih:${item.infoHash}"
        val outFile = File(item.localFilePath)
        val saveDir = outFile.parentFile ?: throw IllegalStateException("Pasta inválida.")
        saveDir.mkdirs()

        val session = SessionManager(false)
        try {
            var activeHandle: com.frostwire.jlibtorrent.TorrentHandle? = null
            var metadataReady = false
            session.addListener(object : AlertListener {
                override fun types(): IntArray = intArrayOf(
                    AlertType.ADD_TORRENT.swig(),
                    AlertType.METADATA_RECEIVED.swig(),
                )

                override fun alert(alert: Alert<*>?) {
                    try {
                        when (alert) {
                            is AddTorrentAlert -> {
                                val h = alert.handle()
                                activeHandle = h
                                if (h.isValid && h.status().hasMetadata()) metadataReady = true
                            }
                            is MetadataReceivedAlert -> {
                                activeHandle = alert.handle()
                                metadataReady = true
                            }
                        }
                    } catch (_: Throwable) {
                    }
                }
            })

            val pack = SettingsPack().apply {
                setEnableDht(true)
                setEnableLsd(true)
                connectionsLimit(60)
                maxQueuedDiskBytes(4 * 1024 * 1024)
            }
            val sessionParams = SessionParams(pack).apply {
                setPosixDiskIO()
            }
            session.start(sessionParams)
            session.download(magnet, saveDir, com.frostwire.jlibtorrent.TorrentFlags.SEQUENTIAL_DOWNLOAD)

            // Wait up to 35s for metadata
            val startMs = System.currentTimeMillis()
            while (!metadataReady && System.currentTimeMillis() - startMs < 35_000L) {
                if (wifiOnly && !isWifiConnected()) {
                    updateItem(item.id) {
                        it.copy(status = DownloadStatus.PAUSED, errorMessage = "Pausado: Wi-Fi desconectado.")
                    }
                    return
                }
                delay(400L)
            }
            val handle = activeHandle ?: session.torrentHandles?.firstOrNull { it != null && it.isValid }
                ?: throw IllegalStateException("Timeout buscando metadados do torrent.")
            if (!handle.isValid) throw IllegalStateException("Handle de torrent inválido.")
            val ti: TorrentInfo = handle.torrentFile() ?: throw IllegalStateException("Metadados indisponíveis.")
            val files = ti.files()
            val numFiles = files.numFiles()
            if (numFiles <= 0) throw IllegalStateException("Nenhum arquivo encontrado no torrent.")
            var chosenIdx = item.fileIdx?.takeIf { it in 0 until numFiles } ?: -1
            if (chosenIdx == -1) {
                var bestSize = -1L
                for (i in 0 until numFiles) {
                    val path = files.filePath(i).lowercase()
                    val size = files.fileSize(i)
                    val isVideo = path.endsWith(".mp4") || path.endsWith(".mkv") || path.endsWith(".avi")
                    if (isVideo && size > bestSize) {
                        bestSize = size
                        chosenIdx = i
                    }
                }
                if (chosenIdx == -1) chosenIdx = 0
            }

            val priorities = Array(numFiles) { i ->
                if (i == chosenIdx) Priority.NORMAL else Priority.IGNORE
            }
            handle.prioritizeFiles(priorities)
            val chosenSize = files.fileSize(chosenIdx).coerceAtLeast(1L)
            val chosenRelPath = files.filePath(chosenIdx)
            val targetVideoFile = File(saveDir, chosenRelPath)

            while (coroutineContextActive() && handle.isValid) {
                if (wifiOnly && !isWifiConnected()) {
                    updateItem(item.id) {
                        it.copy(status = DownloadStatus.PAUSED, errorMessage = "Pausado: Wi-Fi desconectado.")
                    }
                    return
                }
                val st = handle.status()
                val progress = st.progress().coerceIn(0f, 1f)
                val dlBytes = (progress * chosenSize).toLong()
                updateItem(item.id, persist = false) {
                    it.copy(
                        status = DownloadStatus.DOWNLOADING,
                        downloadedBytes = dlBytes,
                        totalBytes = chosenSize,
                        speedBytesPerSec = st.downloadPayloadRate().toLong().coerceAtLeast(0L),
                    )
                }
                if (progress >= 0.999f || (st.isFinished && targetVideoFile.exists())) {
                    updateItem(item.id) {
                        it.copy(
                            status = DownloadStatus.COMPLETED,
                            localFilePath = targetVideoFile.absolutePath,
                            downloadedBytes = targetVideoFile.length().coerceAtLeast(chosenSize),
                            totalBytes = targetVideoFile.length().coerceAtLeast(chosenSize),
                            speedBytesPerSec = 0L,
                            errorMessage = null,
                        )
                    }
                    return
                }
                delay(600L)
            }
        } finally {
            runCatching { session.stop() }
        }
    }

    private suspend fun coroutineContextActive(): Boolean = kotlin.coroutines.coroutineContext.isActive

    private fun fetchText(url: String): String {
        downloadClient.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} ao baixar playlist HLS.")
            return resp.body?.string().orEmpty()
        }
    }

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        return runCatching {
            URI(baseUrl).resolve(relative).toString()
        }.getOrDefault(relative)
    }

    private fun upsertItem(item: DownloadedItem) {
        _downloads.update { list ->
            val filtered = list.filterNot { it.id == item.id }
            listOf(item) + filtered
        }
        persistSnapshot()
    }

    private fun updateItem(
        id: String,
        persist: Boolean = true,
        transform: (DownloadedItem) -> DownloadedItem,
    ) {
        _downloads.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
        if (persist) persistSnapshot()
    }

    private fun persistSnapshot() {
        val snapshot = _downloads.value
        scope.launch {
            storageRepository.saveDownloads(snapshot)
        }
    }
}
