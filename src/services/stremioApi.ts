import {
  AddonConnectionTestState,
  AddonManifest,
  AppLanguage,
  CINEMETA_MANIFEST_URL,
  CatalogDescriptor,
  DEFAULT_GITHUB_RELEASES_LATEST_URL,
  FENIX_FLIX_MANIFEST_URL,
  GitHubUpdateState,
  InstalledAddon,
  KING_CINE_MANIFEST_URL,
  KYDRA_WEB_MANIFEST_URL,
  MetaItem,
  OPENSUBTITLES_MANIFEST_URL,
  ResolvedStream,
  ResourceDescriptor,
  StreamKind,
  SubtitleTrack,
  TrailerInfo,
  VideoEpisode,
  hasAddonResource,
  isFeaturedBrAddon,
} from '../types/models';

const CACHE_CATALOG_MS = 10 * 60 * 1000;
const CACHE_META_MS = 20 * 60 * 1000;
const REQUEST_TIMEOUT_MS = 20_000;

interface CacheEntry<T> {
  value: T;
  expiresAt: number;
}

export class StremioApiClient {
  useCorsProxy = false;
  corsProxyPrefix = '';
  private jsonCache = new Map<string, CacheEntry<unknown>>();

  clearCaches(): void {
    this.jsonCache.clear();
  }

  normalizeManifestUrl(raw: string): string {
    let url = raw.trim();
    if (url.startsWith('stremio://')) {
      url = `https://${url.slice('stremio://'.length)}`;
    } else if (!/^https?:\/\//i.test(url)) {
      url = `https://${url}`;
    }
    const clean = url.split('#')[0].split('?')[0].replace(/\/+$/, '');
    if (!clean.toLowerCase().endsWith('/manifest.json')) {
      return `${clean}/manifest.json`;
    }
    return clean;
  }

  extractBaseUrl(manifestUrl: string): string {
    const normalized = this.normalizeManifestUrl(manifestUrl);
    return normalized.replace(/\/manifest\.json$/i, '').replace(/\/+$/, '');
  }

  resolveRequestUrl(targetUrl: string): string {
    if (!this.useCorsProxy) return targetUrl;
    const prefix = this.corsProxyPrefix.trim();
    if (!prefix) return targetUrl;
    const encoded = encodeURIComponent(targetUrl);
    return prefix.endsWith('?') || prefix.endsWith('=') ? `${prefix}${encoded}` : `${prefix}${encoded}`;
  }

  buildRouteUrl(
    baseUrl: string,
    resource: string,
    type: string,
    id: string,
    extraSegment?: string,
  ): string {
    const cleanBase = baseUrl.replace(/\/+$/, '');
    const encType = encodeURIComponent(type);
    const encId = encodeURIComponent(id);
    if (extraSegment && extraSegment.trim()) {
      return `${cleanBase}/${resource}/${encType}/${encId}/${extraSegment.trim()}.json`;
    }
    return `${cleanBase}/${resource}/${encType}/${encId}.json`;
  }

  private async fetchJson<T>(url: string, ttlMs: number): Promise<T> {
    if (ttlMs > 0) {
      const hit = this.jsonCache.get(url);
      if (hit && hit.expiresAt > Date.now()) {
        return hit.value as T;
      }
    }

    const requestUrl = this.resolveRequestUrl(url);
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

    try {
      const res = await fetch(requestUrl, {
        method: 'GET',
        headers: { Accept: 'application/json' },
        signal: controller.signal,
        cache: ttlMs === 0 ? 'no-store' : 'default',
      });
      if (!res.ok) {
        throw new Error(`HTTP ${res.status}`);
      }
      const data = (await res.json()) as T;
      if (ttlMs > 0) {
        this.jsonCache.set(url, { value: data, expiresAt: Date.now() + ttlMs });
      }
      return data;
    } finally {
      window.clearTimeout(timer);
    }
  }

  async fetchManifest(rawUrl: string): Promise<{ manifestUrl: string; baseUrl: string; manifest: AddonManifest }> {
    const manifestUrl = this.normalizeManifestUrl(rawUrl);
    const baseUrl = this.extractBaseUrl(manifestUrl);
    const json = await this.fetchJson<Record<string, unknown>>(manifestUrl, 0);
    const manifest = this.parseManifest(json, manifestUrl);
    return { manifestUrl, baseUrl, manifest };
  }

  private parseManifest(json: Record<string, unknown>, fallbackUrl: string): AddonManifest {
    const types = Array.isArray(json.types)
      ? json.types.map((x) => String(x)).filter(Boolean)
      : [];
    const idPrefixes = Array.isArray(json.idPrefixes)
      ? json.idPrefixes.map((x) => String(x)).filter(Boolean)
      : [];

    const resources: ResourceDescriptor[] = Array.isArray(json.resources)
      ? json.resources
          .map((item): ResourceDescriptor | null => {
            if (typeof item === 'string') {
              return { name: item, types: [], idPrefixes: [] };
            }
            if (item && typeof item === 'object') {
              const obj = item as Record<string, unknown>;
              const name = String(obj.name ?? '').trim();
              if (!name) return null;
              return {
                name,
                types: Array.isArray(obj.types) ? obj.types.map(String) : [],
                idPrefixes: Array.isArray(obj.idPrefixes) ? obj.idPrefixes.map(String) : [],
              };
            }
            return null;
          })
          .filter((x): x is ResourceDescriptor => x !== null)
      : [];

    const catalogs: CatalogDescriptor[] = Array.isArray(json.catalogs)
      ? json.catalogs
          .map((item): CatalogDescriptor | null => {
            if (!item || typeof item !== 'object') return null;
            const obj = item as Record<string, unknown>;
            const type = String(obj.type ?? '').trim();
            const id = String(obj.id ?? '').trim();
            if (!type || !id) return null;
            const extra = Array.isArray(obj.extra)
              ? obj.extra
                  .map((e) => {
                    if (!e || typeof e !== 'object') return null;
                    const eo = e as Record<string, unknown>;
                    const eName = String(eo.name ?? '').trim();
                    return eName ? { name: eName, isRequired: Boolean(eo.isRequired) } : null;
                  })
                  .filter((x): x is { name: string; isRequired: boolean } => x !== null)
              : [];
            return {
              type,
              id,
              name: String(obj.name ?? id).trim() || id,
              extra,
            };
          })
          .filter((x): x is CatalogDescriptor => x !== null)
      : [];

    return {
      id: String(json.id ?? fallbackUrl),
      name: String(json.name ?? 'Addon').trim() || 'Addon',
      version: String(json.version ?? '1.0.0'),
      description: String(json.description ?? ''),
      logo: typeof json.logo === 'string' ? json.logo : undefined,
      types,
      resources,
      catalogs,
      idPrefixes,
    };
  }

  async testAddonConnection(addon: InstalledAddon): Promise<AddonConnectionTestState> {
    try {
      const fresh = await this.fetchManifest(addon.manifestUrl);
      const supportsStreams = hasAddonResource(fresh.manifest, 'stream');
      let streamCount = 0;
      if (supportsStreams) {
        try {
          const probe = await this.fetchStreams(fresh.baseUrl, 'movie', 'tt1877830', fresh.manifest.name);
          streamCount = probe.length;
        } catch {
          // Optional probe; manifest already succeeded.
        }
      }
      return {
        isTesting: false,
        success: true,
        routeUsed: this.useCorsProxy && this.corsProxyPrefix.trim() ? 'Proxy CORS' : 'Conexão Direta',
        catalogCount: fresh.manifest.catalogs.length,
        streamCount,
        supportsStreams,
        message: `${fresh.manifest.name} v${fresh.manifest.version} online • ${fresh.manifest.catalogs.length} catálogo(s)${
          supportsStreams ? ` • ${streamCount} fonte(s) no teste` : ''
        }`,
      };
    } catch (err) {
      return {
        isTesting: false,
        success: false,
        catalogCount: 0,
        streamCount: 0,
        supportsStreams: false,
        message: err instanceof Error ? err.message : 'Falha ao conectar no addon.',
      };
    }
  }

  async fetchCatalog(params: {
    baseUrl: string;
    type: string;
    catalogId: string;
    searchQuery?: string;
    genre?: string;
    skip?: number;
    sourceAddonName?: string;
    bypassCache?: boolean;
  }): Promise<MetaItem[]> {
    const parts: string[] = [];
    if (params.searchQuery?.trim()) {
      parts.push(`search=${encodeURIComponent(params.searchQuery.trim())}`);
    }
    if (params.genre?.trim()) {
      parts.push(`genre=${encodeURIComponent(params.genre.trim())}`);
    }
    if (params.skip && params.skip > 0 && !params.searchQuery?.trim()) {
      parts.push(`skip=${params.skip}`);
    }
    const url = this.buildRouteUrl(
      params.baseUrl,
      'catalog',
      params.type,
      params.catalogId,
      parts.length > 0 ? parts.join('&') : undefined,
    );
    const json = await this.fetchJson<{ metas?: Record<string, unknown>[] }>(
      url,
      params.bypassCache ? 0 : CACHE_CATALOG_MS,
    );
    const metas = Array.isArray(json.metas) ? json.metas : [];
    return metas
      .map((obj) => this.parseMetaItem(obj, params.type, params.sourceAddonName))
      .filter((x): x is MetaItem => x !== null);
  }

  async fetchMeta(
    baseUrl: string,
    type: string,
    id: string,
    sourceAddonName?: string,
    bypassCache = false,
  ): Promise<MetaItem> {
    const url = this.buildRouteUrl(baseUrl, 'meta', type, id);
    const json = await this.fetchJson<{ meta?: Record<string, unknown> }>(
      url,
      bypassCache ? 0 : CACHE_META_MS,
    );
    if (!json.meta) throw new Error('Metadados vazios retornados pelo addon.');
    const parsed = this.parseMetaItem(json.meta, type, sourceAddonName);
    if (!parsed) throw new Error('Metadados incompletos.');
    return parsed;
  }

  async fetchRichMeta(
    addons: InstalledAddon[],
    type: string,
    id: string,
    preferredAddonName?: string,
  ): Promise<MetaItem | null> {
    const enabledMetaAddons = addons.filter(
      (a) =>
        a.isEnabled &&
        a.manifest.resources.some((r) => r.name.toLowerCase() === 'meta'),
    );
    const ordered = [...enabledMetaAddons].sort((a, b) => {
      const aPref = preferredAddonName && a.manifest.name === preferredAddonName ? 2 : 0;
      const bPref = preferredAddonName && b.manifest.name === preferredAddonName ? 2 : 0;
      const aCine = a.manifestUrl.includes('v3-cinemeta') ? 1 : 0;
      const bCine = b.manifestUrl.includes('v3-cinemeta') ? 1 : 0;
      return bPref + bCine - (aPref + aCine);
    });

    if (!ordered.some((a) => a.manifestUrl.includes('v3-cinemeta')) && id.startsWith('tt')) {
      ordered.push({
        manifestUrl: CINEMETA_MANIFEST_URL,
        baseUrl: 'https://v3-cinemeta.strem.io',
        isEnabled: true,
        isDefault: true,
        manifest: {
          id: 'com.linvo.cinemeta',
          name: 'Cinemeta',
          version: '3.0.12',
          description: '',
          types: ['movie', 'series'],
          resources: [{ name: 'meta', types: ['movie', 'series'], idPrefixes: ['tt'] }],
          catalogs: [],
          idPrefixes: ['tt'],
        },
      });
    }

    const candidates = ordered.slice(0, 4);
    const settled = await Promise.allSettled(
      candidates.map(async (addon) => {
        try {
          return await this.fetchMeta(addon.baseUrl, type, id, addon.manifest.name);
        } catch {
          if (type.toLowerCase() === 'anime' && id.startsWith('tt')) {
            return await this.fetchMeta(addon.baseUrl, 'series', id, addon.manifest.name);
          }
          throw new Error('meta unavailable');
        }
      }),
    );

    const results: MetaItem[] = [];
    for (const r of settled) {
      if (r.status === 'fulfilled') results.push(r.value);
    }
    if (results.length === 0) return null;

    results.sort((a, b) => {
      const score = (m: MetaItem) =>
        m.videos.length * 10 +
        (m.description ? 5 : 0) +
        (m.background ? 3 : 0) +
        m.cast.length +
        m.trailers.length * 2;
      return score(b) - score(a);
    });

    return results[0];
  }

  async fetchStreams(
    baseUrl: string,
    type: string,
    id: string,
    addonName: string,
  ): Promise<ResolvedStream[]> {
    const url = this.buildRouteUrl(baseUrl, 'stream', type, id);
    const json = await this.fetchJson<{ streams?: Record<string, unknown>[] }>(url, 0);
    const list = Array.isArray(json.streams) ? json.streams : [];
    return list
      .map((obj, idx) => this.parseStream(obj, addonName, idx))
      .filter((x): x is ResolvedStream => x !== null);
  }

  async fetchAllStreams(
    addons: InstalledAddon[],
    type: string,
    targetId: string,
  ): Promise<{ streams: ResolvedStream[]; queriedCount: number; hadSuccess: boolean; lastError?: string }> {
    const streamAddons = addons
      .filter((a) => a.isEnabled && hasAddonResource(a.manifest, 'stream'))
      .sort((a, b) => Number(isFeaturedBrAddon(b)) - Number(isFeaturedBrAddon(a)));

    if (streamAddons.length === 0) {
      return { streams: [], queriedCount: 0, hadSuccess: true };
    }

    const settled = await Promise.allSettled(
      streamAddons.map(async (addon) => {
        const primary = await this.fetchStreams(addon.baseUrl, type, targetId, addon.manifest.name);
        if (type.toLowerCase() === 'anime' && primary.length === 0 && targetId.startsWith('tt')) {
          return this.fetchStreams(addon.baseUrl, 'series', targetId, addon.manifest.name);
        }
        return primary;
      }),
    );

    const all: ResolvedStream[] = [];
    let hadSuccess = false;
    let lastError: string | undefined;

    for (const res of settled) {
      if (res.status === 'fulfilled') {
        hadSuccess = true;
        all.push(...res.value);
      } else {
        lastError = res.reason instanceof Error ? res.reason.message : String(res.reason);
      }
    }

    const seen = new Set<string>();
    const deduped: ResolvedStream[] = [];
    for (const s of all) {
      const key = `${s.addonName}|${s.url ?? ''}|${s.externalUrl ?? ''}|${s.infoHash ?? ''}`;
      if (!seen.has(key)) {
        seen.add(key);
        deduped.push(s);
      }
    }

    deduped.sort((a, b) => Number(b.isDirectPlayable) - Number(a.isDirectPlayable));
    return { streams: deduped, queriedCount: streamAddons.length, hadSuccess, lastError };
  }

  async fetchSubtitles(
    baseUrl: string,
    type: string,
    id: string,
    addonName: string,
  ): Promise<SubtitleTrack[]> {
    const url = this.buildRouteUrl(baseUrl, 'subtitles', type, id);
    const json = await this.fetchJson<{ subtitles?: Record<string, unknown>[] }>(url, CACHE_META_MS);
    const list = Array.isArray(json.subtitles) ? json.subtitles : [];
    return list
      .map((obj, idx): SubtitleTrack | null => {
        const subUrl = typeof obj.url === 'string' ? obj.url.trim() : '';
        if (!subUrl || !/^https?:\/\//i.test(subUrl)) return null;
        const lang = String(obj.lang ?? 'und').trim();
        const lower = lang.toLowerCase();
        const isPt =
          lower === 'por' ||
          lower === 'pt' ||
          lower.startsWith('pt-') ||
          lower.startsWith('pt_') ||
          lower.includes('pob');
        const displayLang =
          lower === 'por' || lower === 'pob' || lower.startsWith('pt')
            ? 'Português'
            : lower === 'eng' || lower.startsWith('en')
            ? 'English'
            : lower === 'spa' || lower.startsWith('es')
            ? 'Español'
            : lang.toUpperCase();
        return {
          id: String(obj.id ?? `${addonName}_${idx}`),
          addonName,
          url: subUrl,
          lang,
          displayLang,
          isPortuguese: isPt,
        };
      })
      .filter((x): x is SubtitleTrack => x !== null)
      .sort((a, b) => Number(b.isPortuguese) - Number(a.isPortuguese));
  }

  async fetchSubtitleAsVttBlobUrl(rawUrl: string): Promise<string> {
    const requestUrl = this.resolveRequestUrl(rawUrl);
    const res = await fetch(requestUrl);
    if (!res.ok) throw new Error(`Falha ao baixar legenda (HTTP ${res.status})`);
    const text = await res.text();
    const vtt = text.trimStart().startsWith('WEBVTT')
      ? text
      : 'WEBVTT\n\n' +
        text
          .replace(/\r\n/g, '\n')
          .replace(/(\d{2}:\d{2}:\d{2}),(\d{3})/g, '$1.$2');
    const blob = new Blob([vtt], { type: 'text/vtt;charset=utf-8' });
    return URL.createObjectURL(blob);
  }

  private parseMetaItem(
    obj: Record<string, unknown>,
    fallbackType: string,
    sourceAddonName?: string,
  ): MetaItem | null {
    const id = String(obj.id ?? obj.imdb_id ?? obj.imdbId ?? '').trim();
    const name = String(obj.name ?? obj.title ?? '').trim();
    if (!id || !name) return null;

    const genres = Array.isArray(obj.genres)
      ? obj.genres.map(String)
      : Array.isArray(obj.genre)
      ? obj.genre.map(String)
      : [];

    const videos: VideoEpisode[] = Array.isArray(obj.videos)
      ? obj.videos
          .map((v): VideoEpisode | null => {
            if (!v || typeof v !== 'object') return null;
            const vo = v as Record<string, unknown>;
            const vid = String(vo.id ?? '').trim();
            if (!vid) return null;
            return {
              id: vid,
              title: String(vo.title ?? vo.name ?? `Episódio ${vo.episode ?? vo.number ?? ''}`).trim(),
              season: Number(vo.season ?? 1) || 0,
              episode: Number(vo.episode ?? vo.number ?? 1) || 0,
              released: typeof vo.released === 'string' ? vo.released : undefined,
              thumbnail: typeof vo.thumbnail === 'string' ? vo.thumbnail : undefined,
              overview: typeof vo.overview === 'string' ? vo.overview : undefined,
            };
          })
          .filter((x): x is VideoEpisode => x !== null)
      : [];

    const trailers: TrailerInfo[] = Array.isArray(obj.trailers)
      ? obj.trailers
          .map((t): TrailerInfo | null => {
            if (!t || typeof t !== 'object') return null;
            const to = t as Record<string, unknown>;
            const source = String(to.source ?? '').trim();
            if (!source) return null;
            return {
              source,
              type: String(to.type ?? 'Trailer'),
              title: typeof to.title === 'string' ? to.title : undefined,
            };
          })
          .filter((x): x is TrailerInfo => x !== null)
      : [];

    return {
      id,
      type: String(obj.type ?? fallbackType).trim() || fallbackType,
      name,
      poster: typeof obj.poster === 'string' && obj.poster ? obj.poster : undefined,
      background: typeof obj.background === 'string' && obj.background ? obj.background : undefined,
      logo: typeof obj.logo === 'string' && obj.logo ? obj.logo : undefined,
      description: typeof obj.description === 'string' ? obj.description : undefined,
      releaseInfo: obj.releaseInfo != null ? String(obj.releaseInfo) : obj.year != null ? String(obj.year) : undefined,
      imdbRating: obj.imdbRating != null ? String(obj.imdbRating) : undefined,
      genres,
      cast: Array.isArray(obj.cast) ? obj.cast.map(String) : [],
      director: Array.isArray(obj.director) ? obj.director.map(String) : [],
      runtime: typeof obj.runtime === 'string' ? obj.runtime : undefined,
      country: typeof obj.country === 'string' ? obj.country : undefined,
      videos,
      trailers,
      sourceAddonName,
    };
  }

  private parseStream(
    obj: Record<string, unknown>,
    addonName: string,
    index: number,
  ): ResolvedStream | null {
    const rawUrl = typeof obj.url === 'string' && obj.url.trim() ? obj.url.trim() : undefined;
    const externalUrl =
      typeof obj.externalUrl === 'string' && obj.externalUrl.trim()
        ? obj.externalUrl.trim()
        : undefined;
    const infoHash =
      typeof obj.infoHash === 'string' && obj.infoHash.trim() ? obj.infoHash.trim() : undefined;
    const magnetFromUrl = rawUrl?.toLowerCase().startsWith('magnet:') ? rawUrl : undefined;
    const directHttpUrl =
      rawUrl && /^https?:\/\//i.test(rawUrl) ? rawUrl : undefined;

    if (!directHttpUrl && !externalUrl && !infoHash && !magnetFromUrl) return null;

    const name = String(obj.name ?? addonName).trim() || addonName;
    const title = String(obj.title ?? obj.description ?? name).trim() || name;

    const behavior = (obj.behaviorHints ?? {}) as Record<string, unknown>;
    const proxyHeaders = (behavior.proxyHeaders ?? {}) as Record<string, unknown>;
    const rawReqHeaders = (proxyHeaders.request ?? {}) as Record<string, unknown>;
    const requestHeaders: Record<string, string> = {};
    for (const [k, v] of Object.entries(rawReqHeaders)) {
      if (typeof v === 'string') requestHeaders[k] = v;
    }

    const trackers = Array.isArray(obj.sources)
      ? obj.sources
          .map(String)
          .filter((s) => s.startsWith('tracker:'))
          .map((s) => s.slice('tracker:'.length))
      : [];

    const isP2p = Boolean(infoHash || magnetFromUrl);
    let kind: StreamKind = 'DIRECT';
    if (directHttpUrl) {
      if (/\.m3u8(\?|$)/i.test(directHttpUrl)) kind = 'HLS';
      else if (/\.(mp4|m4v|mov)(\?|$)/i.test(directHttpUrl)) kind = 'MP4';
      else kind = 'DIRECT';
    } else if (isP2p) {
      kind = 'TORRENT';
    } else {
      kind = 'EXTERNAL';
    }

    const magnetUri =
      magnetFromUrl ??
      (infoHash
        ? `magnet:?xt=urn:btih:${encodeURIComponent(infoHash)}&dn=${encodeURIComponent(title)}${trackers
            .map((t) => `&tr=${encodeURIComponent(t)}`)
            .join('')}`
        : undefined);

    return {
      id: `${addonName}_${index}_${infoHash ?? directHttpUrl ?? externalUrl ?? index}`,
      addonName,
      name,
      title,
      url: directHttpUrl,
      externalUrl,
      infoHash,
      kind,
      isDirectPlayable: Boolean(directHttpUrl),
      isP2pPlayable: isP2p,
      fileIdx: typeof obj.fileIdx === 'number' ? obj.fileIdx : undefined,
      trackers,
      magnetUri,
      requestHeaders,
    };
  }

  async checkGitHubUpdate(versionJsonUrl: string, currentVersion: string): Promise<GitHubUpdateState> {
    try {
      const base = versionJsonUrl.trim();
      const sep = base.includes('?') ? '&' : '?';
      const url = `${base}${sep}t=${Date.now()}`;
      const res = await fetch(url, { cache: 'no-store' });
      if (!res.ok) {
        return { kind: 'ERROR', message: `Não foi possível verificar atualização (HTTP ${res.status}).` };
      }
      const json = (await res.json()) as Record<string, unknown>;
      const latest = String(
        json.version ?? json.latestVersion ?? json.latest_version ?? json.versao ?? json.tag_name ?? '',
      ).trim();
      if (!latest) {
        return { kind: 'ERROR', message: 'O versao.json não contém o campo "version".' };
      }
      const notes = String(
        json.notes ?? json.changelog ?? json.releaseNotes ?? json.novidades ?? json.body ?? '',
      ).trim();
      const releaseUrl = String(
        json.releaseUrl ??
          json.release_url ??
          json.apkUrl ??
          json.ipaUrl ??
          json.downloadUrl ??
          json.url ??
          DEFAULT_GITHUB_RELEASES_LATEST_URL,
      ).trim();
      if (isVersionNewer(latest, currentVersion)) {
        return {
          kind: 'UPDATE_AVAILABLE',
          currentVersion,
          latestVersion: latest,
          releaseNotes: notes,
          releaseUrl: /^https?:\/\//i.test(releaseUrl) ? releaseUrl : DEFAULT_GITHUB_RELEASES_LATEST_URL,
        };
      }
      return { kind: 'UP_TO_DATE', versionName: currentVersion, checkedUrl: releaseUrl };
    } catch (err) {
      return {
        kind: 'ERROR',
        message: err instanceof Error ? err.message : 'Erro de rede ao verificar atualizações.',
      };
    }
  }

  static formatCatalogTitle(rawName: string, type: string, _lang: AppLanguage): string {
    const t = type.toLowerCase();
    const typeLabel =
      t === 'movie' ? 'Filmes' : t === 'series' ? 'Séries' : t === 'anime' ? 'Animes' : type.toUpperCase();
    const lower = rawName.trim().toLowerCase();
    const translated =
      lower === 'popular' || lower === 'top'
        ? 'Populares'
        : lower === 'featured'
        ? 'Em Destaque'
        : lower === 'new'
        ? 'Lançamentos'
        : lower === 'year'
        ? 'Por Ano'
        : lower === 'imdb rating'
        ? 'Mais Avaliados'
        : lower === 'last videos'
        ? 'Recentes'
        : rawName;
    return `${translated} - ${typeLabel}`;
  }
}

export function isVersionNewer(latestVersion: string, currentVersion: string): boolean {
  const parse = (raw: string) =>
    raw
      .trim()
      .replace(/^v/i, '')
      .split('-')[0]
      .split('+')[0]
      .split('.')
      .map((s) => parseInt(s, 10) || 0);
  const l = parse(latestVersion);
  const c = parse(currentVersion);
  const max = Math.max(l.length, c.length);
  for (let i = 0; i < max; i++) {
    const a = l[i] ?? 0;
    const b = c[i] ?? 0;
    if (a > b) return true;
    if (a < b) return false;
  }
  return false;
}

export function createDefaultAddons(): InstalledAddon[] {
  return [
    {
      manifestUrl: FENIX_FLIX_MANIFEST_URL,
      baseUrl: 'https://fenixflix.fenixhub.online',
      isEnabled: true,
      isDefault: true,
      manifest: {
        id: 'org.fenixflix.addon',
        name: 'Fênix Flix',
        version: '1.0.0',
        description: 'Filmes, séries, novelas, doramas e animes dublados/legendados PT-BR.',
        types: ['movie', 'series', 'anime'],
        resources: [
          { name: 'catalog', types: ['movie', 'series', 'anime'], idPrefixes: [] },
          { name: 'meta', types: ['movie', 'series', 'anime'], idPrefixes: [] },
          { name: 'stream', types: ['movie', 'series', 'anime'], idPrefixes: [] },
        ],
        catalogs: [],
        idPrefixes: ['tt', 'tmdb:', 'fenix:'],
      },
    },
    {
      manifestUrl: KING_CINE_MANIFEST_URL,
      baseUrl: 'https://79-182-27-188.sslip.io',
      isEnabled: true,
      isDefault: true,
      manifest: {
        id: 'com.kingcine.addon',
        name: 'King Cine',
        version: '1.0.0',
        description: 'Filmes, séries e TV ao vivo em Português.',
        types: ['movie', 'series', 'tv'],
        resources: [
          { name: 'catalog', types: ['movie', 'series', 'tv'], idPrefixes: [] },
          { name: 'meta', types: ['movie', 'series', 'tv'], idPrefixes: [] },
          { name: 'stream', types: ['movie', 'series', 'tv'], idPrefixes: ['tt', 'kc-tv:'] },
        ],
        catalogs: [],
        idPrefixes: ['tt', 'kc-tv:'],
      },
    },
    {
      manifestUrl: KYDRA_WEB_MANIFEST_URL,
      baseUrl: 'https://kydra-addon.vercel.app',
      isEnabled: true,
      isDefault: true,
      manifest: {
        id: 'com.kydra.web',
        name: 'Kydra Web',
        version: '1.0.0',
        description: 'Streams de filmes e séries em Português.',
        types: ['movie', 'series'],
        resources: [
          { name: 'meta', types: ['movie', 'series'], idPrefixes: ['tt', 'tmdb:'] },
          { name: 'stream', types: ['movie', 'series'], idPrefixes: ['tt', 'tmdb:'] },
        ],
        catalogs: [],
        idPrefixes: ['tt', 'tmdb:'],
      },
    },
    {
      manifestUrl: CINEMETA_MANIFEST_URL,
      baseUrl: 'https://v3-cinemeta.strem.io',
      isEnabled: true,
      isDefault: true,
      manifest: {
        id: 'com.linvo.cinemeta',
        name: 'Cinemeta',
        version: '3.0.12',
        description: 'Catálogos oficiais de filmes e séries, sinopses e notas IMDb.',
        types: ['movie', 'series'],
        resources: [
          { name: 'catalog', types: ['movie', 'series'], idPrefixes: [] },
          { name: 'meta', types: ['movie', 'series'], idPrefixes: ['tt'] },
        ],
        catalogs: [
          { type: 'movie', id: 'top', name: 'Popular', extra: [{ name: 'search' }, { name: 'genre' }, { name: 'skip' }] },
          { type: 'series', id: 'top', name: 'Popular', extra: [{ name: 'search' }, { name: 'genre' }, { name: 'skip' }] },
          { type: 'movie', id: 'imdbRating', name: 'IMDB Rating', extra: [{ name: 'genre' }, { name: 'skip' }] },
          { type: 'series', id: 'imdbRating', name: 'IMDB Rating', extra: [{ name: 'genre' }, { name: 'skip' }] },
        ],
        idPrefixes: ['tt'],
      },
    },
    {
      manifestUrl: OPENSUBTITLES_MANIFEST_URL,
      baseUrl: 'https://opensubtitles-v3.strem.io',
      isEnabled: true,
      isDefault: true,
      manifest: {
        id: 'org.stremio.opensubtitlesv3',
        name: 'OpenSubtitles v3',
        version: '1.0.0',
        description: 'Legendas oficiais em Português e outros idiomas.',
        types: ['movie', 'series', 'anime'],
        resources: [{ name: 'subtitles', types: ['movie', 'series', 'anime'], idPrefixes: ['tt'] }],
        catalogs: [],
        idPrefixes: ['tt'],
      },
    },
  ];
}
