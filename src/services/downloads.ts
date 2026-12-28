import { Capacitor } from '@capacitor/core';
import { Filesystem, Directory } from '@capacitor/filesystem';
import { DownloadedItem, MetaItem, ResolvedStream, VideoEpisode, buildDownloadId } from '../types/models';
import { storage } from './storage';

const DOWNLOAD_DIR = 'CineStreamDownloads';

export function isNativeIos(): boolean {
  return Capacitor.isNativePlatform() && Capacitor.getPlatform() === 'ios';
}

export async function startOfflineDownload(params: {
  meta: MetaItem;
  episode?: VideoEpisode;
  stream: ResolvedStream;
  existing: DownloadedItem[];
  onProgress: (updated: DownloadedItem[]) => void;
}): Promise<{ ok: boolean; message: string; list: DownloadedItem[] }> {
  const { meta, episode, stream, existing, onProgress } = params;

  if (!stream.url || !stream.isDirectPlayable) {
    return {
      ok: false,
      message:
        'No iOS, apenas links diretos MP4/M4V suportam download offline no aplicativo. Para P2P/Magnet, use um app externo (Outplayer/Infuse/VLC).',
      list: existing,
    };
  }

  if (stream.kind === 'HLS') {
    return {
      ok: false,
      message:
        'Streams HLS (.m3u8) são fragmentados e não podem ser salvos diretamente no sandbox WebView do iOS. Use um stream MP4 ou assista online.',
      list: existing,
    };
  }

  const id = buildDownloadId(meta.type, meta.id, episode?.season, episode?.episode);
  const ext = /\.m4v/i.test(stream.url) ? 'm4v' : 'mp4';
  const filePath = `${DOWNLOAD_DIR}/${id}.${ext}`;

  const item: DownloadedItem = {
    id,
    mediaId: meta.id,
    mediaType: meta.type,
    title: meta.name,
    poster: meta.poster,
    background: meta.background,
    episodeId: episode?.id,
    season: episode?.season,
    episode: episode?.episode,
    episodeTitle: episode?.title,
    streamAddonName: stream.addonName,
    qualityLabel: stream.name,
    localFilePath: filePath,
    sourceUrl: stream.url,
    downloadedBytes: 0,
    totalBytes: 0,
    status: 'DOWNLOADING',
    createdAtMs: Date.now(),
  };

  let currentList = [item, ...existing.filter((d) => d.id !== id)];
  onProgress(currentList);
  await storage.saveDownloads(currentList);

  try {
    if (Capacitor.isNativePlatform()) {
      await Filesystem.mkdir({
        path: DOWNLOAD_DIR,
        directory: Directory.Documents,
        recursive: true,
      }).catch(() => {});

      const result = await Filesystem.downloadFile({
        url: stream.url,
        path: filePath,
        directory: Directory.Documents,
        progress: true,
      });

      const finished: DownloadedItem = {
        ...item,
        localFilePath: result.path ?? filePath,
        status: 'COMPLETED',
      };
      currentList = currentList.map((d) => (d.id === id ? finished : d));
      await storage.saveDownloads(currentList);
      onProgress(currentList);
      return { ok: true, message: 'Download concluído na pasta Documentos do CineStream!', list: currentList };
    }

    // Web/Safari fallback: triggers native browser download directly
    const anchor = document.createElement('a');
    anchor.href = stream.url;
    anchor.download = `${meta.name.replace(/[^a-zA-Z0-9_-]/g, '_')}.${ext}`;
    anchor.target = '_blank';
    anchor.rel = 'noopener noreferrer';
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();

    const completedWeb: DownloadedItem = { ...item, status: 'COMPLETED' };
    currentList = currentList.map((d) => (d.id === id ? completedWeb : d));
    await storage.saveDownloads(currentList);
    onProgress(currentList);
    return {
      ok: true,
      message: 'Download iniciado pelo Safari / gerenciador de arquivos do iOS.',
      list: currentList,
    };
  } catch (err) {
    const failed: DownloadedItem = {
      ...item,
      status: 'FAILED',
      errorMessage: err instanceof Error ? err.message : 'Falha no download.',
    };
    currentList = currentList.map((d) => (d.id === id ? failed : d));
    await storage.saveDownloads(currentList);
    onProgress(currentList);
    return { ok: false, message: failed.errorMessage ?? 'Erro no download.', list: currentList };
  }
}

export async function removeOfflineDownload(
  item: DownloadedItem,
  existing: DownloadedItem[],
): Promise<DownloadedItem[]> {
  if (Capacitor.isNativePlatform()) {
    await Filesystem.deleteFile({
      path: item.localFilePath,
      directory: Directory.Documents,
    }).catch(() => {});
  }
  const updated = existing.filter((d) => d.id !== item.id);
  await storage.saveDownloads(updated);
  return updated;
}

export function resolveOfflinePlaybackUrl(item: DownloadedItem): string {
  if (Capacitor.isNativePlatform() && item.localFilePath) {
    return Capacitor.convertFileSrc(item.localFilePath);
  }
  return item.sourceUrl ?? item.localFilePath;
}
