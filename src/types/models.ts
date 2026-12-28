export const APP_VERSION = '1.3.0';
export const APP_BUILD_NUMBER = 3;

export const CINEMETA_MANIFEST_URL = 'https://v3-cinemeta.strem.io/manifest.json';
export const OPENSUBTITLES_MANIFEST_URL = 'https://opensubtitles-v3.strem.io/manifest.json';
export const FENIX_FLIX_MANIFEST_URL = 'https://fenixflix.fenixhub.online/manifest.json';
export const KING_CINE_MANIFEST_URL = 'https://79-182-27-188.sslip.io/manifest.json';
export const KYDRA_WEB_MANIFEST_URL = 'https://kydra-addon.vercel.app/manifest.json';
export const PUBLIC_DOMAIN_MANIFEST_URL = 'https://publicdomainmovies.net/manifest.json';
export const DEFAULT_CORS_PROXY_PREFIX = 'https://corsproxy.io/?';
export const DEFAULT_GITHUB_VERSION_JSON_URL =
  'https://raw.githubusercontent.com/caiogamesbr96-create/cinestream/main/versao.json';
export const DEFAULT_GITHUB_RELEASES_LATEST_URL =
  'https://github.com/caiogamesbr96-create/cinestream/releases/latest';

export const MAX_PROFILES = 4;
export const MAX_FAVORITES = 120;
export const MAX_CONTINUE_WATCHING = 60;

export type AppLanguage = 'pt-BR' | 'en' | 'es';
export type AuthSessionMode = 'UNDECIDED' | 'GOOGLE' | 'PAIRED_TV' | 'GUEST';
export type HomeFilter = 'HOME' | 'MOVIES' | 'SERIES' | 'ANIMES' | 'FAN_MADE' | 'DOWNLOADS';
export type TypeFilterOption = 'ALL' | 'MOVIE' | 'SERIES' | 'ANIME';
export type GenreOption =
  | 'ALL'
  | 'ACTION'
  | 'COMEDY'
  | 'DRAMA'
  | 'HORROR'
  | 'SCI_FI'
  | 'ANIME'
  | 'DOCUMENTARY';
export type YearFilterOption =
  | 'ALL'
  | 'Y2026'
  | 'Y2025'
  | 'Y2024'
  | 'Y2023'
  | 'D2020S'
  | 'D2010S'
  | 'D2000S'
  | 'CLASSIC';
export type SortOption = 'DEFAULT' | 'NEWEST' | 'RATING' | 'TITLE_ASC';
export type VideoAspectRatio = 'FIT' | 'FILL' | 'STRETCH' | 'RATIO_16_9';
export type StreamKind = 'HLS' | 'MP4' | 'DIRECT' | 'EXTERNAL' | 'TORRENT';
export type ProfileAvatarId =
  | 'movie'
  | 'star'
  | 'heart'
  | 'game'
  | 'rocket'
  | 'music'
  | 'pets'
  | 'person';
export type SubtitleSizePref = 'SMALL' | 'MEDIUM' | 'LARGE' | 'EXTRA_LARGE';
export type SubtitleColorPref = 'WHITE' | 'YELLOW' | 'CYAN';
export type SubtitleBgPref = 'TRANSPARENT' | 'SHADOW' | 'BLACK_BOX';
export type VideoQualityPref = 'AUTO' | 'P1080' | 'P720' | 'P480';
export type InterfaceLayoutPref = 'AUTO' | 'IPHONE' | 'IPAD';
export type DownloadStatus = 'QUEUED' | 'DOWNLOADING' | 'PAUSED' | 'COMPLETED' | 'FAILED';

export interface ThemePreferences {
  isDarkMode: boolean;
  accentColor: string;
  backgroundColor: string;
}

export interface ThemePreset {
  id: string;
  name: string;
  accent: string;
  darkBg: string;
  lightBg: string;
}

export const DEFAULT_THEME_PREFS: ThemePreferences = {
  isDarkMode: true,
  accentColor: '#E50914',
  backgroundColor: '#09090D',
};

export const THEME_PRESETS: ThemePreset[] = [
  { id: 'crimson', name: 'Cinema', accent: '#E50914', darkBg: '#09090D', lightBg: '#F4F5F8' },
  { id: 'cyan', name: 'Ocean', accent: '#06B6D4', darkBg: '#07111A', lightBg: '#F0F9FF' },
  { id: 'violet', name: 'Violet', accent: '#8B5CF6', darkBg: '#0D0A18', lightBg: '#F5F3FF' },
  { id: 'emerald', name: 'Emerald', accent: '#10B981', darkBg: '#07130F', lightBg: '#ECFDF5' },
  { id: 'amber', name: 'Amber', accent: '#F59E0B', darkBg: '#141007', lightBg: '#FFFBEB' },
  { id: 'rose', name: 'Rose', accent: '#F43F5E', darkBg: '#14090D', lightBg: '#FFF1F2' },
];

export const PROFILE_AVATARS: { id: ProfileAvatarId; label: string; emoji: string; color: string }[] = [
  { id: 'movie', label: 'Cinema', emoji: '🎬', color: '#E50914' },
  { id: 'star', label: 'Estrela', emoji: '⭐', color: '#F59E0B' },
  { id: 'heart', label: 'Favorito', emoji: '❤️', color: '#F43F5E' },
  { id: 'game', label: 'Gamer', emoji: '🎮', color: '#8B5CF6' },
  { id: 'rocket', label: 'Sci-Fi', emoji: '🚀', color: '#06B6D4' },
  { id: 'music', label: 'Música', emoji: '🎵', color: '#10B981' },
  { id: 'pets', label: 'Pet', emoji: '🐾', color: '#EC4899' },
  { id: 'person', label: 'Clássico', emoji: '👤', color: '#3B82F6' },
];

export interface RecommendedAddon {
  id: string;
  name: string;
  description: string;
  manifestUrl: string | null;
  badge: string;
  tags: string[];
  isCustomPrompt?: boolean;
}

export const RECOMMENDED_OPEN_ADDONS: RecommendedAddon[] = [
  {
    id: 'fenix_flix',
    name: 'Fênix Flix (PT-BR)',
    description:
      'Addon comunitário brasileiro para filmes, séries, novelas, doramas e animes dublados e legendados em Português.',
    manifestUrl: FENIX_FLIX_MANIFEST_URL,
    badge: 'PT-BR',
    tags: ['catalog', 'meta', 'stream'],
  },
  {
    id: 'king_cine',
    name: 'King Cine (PT-BR)',
    description: 'Addon comunitário brasileiro para filmes, séries e TV ao vivo em Português.',
    manifestUrl: KING_CINE_MANIFEST_URL,
    badge: 'PT-BR',
    tags: ['catalog', 'meta', 'stream', 'subtitles'],
  },
  {
    id: 'kydra_web',
    name: 'Kydra Web (PT-BR)',
    description: 'Addon comunitário brasileiro para streams de filmes e séries em Português.',
    manifestUrl: KYDRA_WEB_MANIFEST_URL,
    badge: 'PT-BR',
    tags: ['meta', 'stream'],
  },
  {
    id: 'cinemeta',
    name: 'Cinemeta (Oficial)',
    description: 'Catálogos principais de Filmes e Séries, sinopses, elenco e notas IMDb.',
    manifestUrl: CINEMETA_MANIFEST_URL,
    badge: 'Oficial',
    tags: ['catalog', 'meta'],
  },
  {
    id: 'opensubtitles_v3',
    name: 'OpenSubtitles v3 (Oficial)',
    description: 'Legendas automáticas em Português e dezenas de outros idiomas.',
    manifestUrl: OPENSUBTITLES_MANIFEST_URL,
    badge: 'Oficial',
    tags: ['subtitles'],
  },
  {
    id: 'publicdomainmovies',
    name: 'Public Domain Movies',
    description: 'Filmes clássicos de domínio público com reprodução direta aberta.',
    manifestUrl: PUBLIC_DOMAIN_MANIFEST_URL,
    badge: 'Aberto',
    tags: ['catalog', 'meta', 'stream'],
  },
  {
    id: 'custom_local_iptv',
    name: 'IPTV / URL Personalizada',
    description:
      'Cole acima o link manifest.json de qualquer addon comunitário compatível com Stremio SDK v3.',
    manifestUrl: null,
    badge: 'Comunidade',
    tags: ['catalog', 'stream'],
    isCustomPrompt: true,
  },
];

export interface ExtraDescriptor {
  name: string;
  isRequired?: boolean;
}

export interface ResourceDescriptor {
  name: string;
  types: string[];
  idPrefixes: string[];
}

export interface CatalogDescriptor {
  type: string;
  id: string;
  name: string;
  extra: ExtraDescriptor[];
}

export interface AddonManifest {
  id: string;
  name: string;
  version: string;
  description: string;
  logo?: string;
  types: string[];
  resources: ResourceDescriptor[];
  catalogs: CatalogDescriptor[];
  idPrefixes: string[];
}

export interface InstalledAddon {
  manifestUrl: string;
  baseUrl: string;
  manifest: AddonManifest;
  isEnabled: boolean;
  isDefault: boolean;
}

export interface TrailerInfo {
  source: string;
  type: string;
  title?: string;
}

export interface VideoEpisode {
  id: string;
  title: string;
  season: number;
  episode: number;
  released?: string;
  thumbnail?: string;
  overview?: string;
}

export interface MetaItem {
  id: string;
  type: string;
  name: string;
  poster?: string;
  background?: string;
  logo?: string;
  description?: string;
  releaseInfo?: string;
  imdbRating?: string;
  genres: string[];
  cast: string[];
  director: string[];
  runtime?: string;
  country?: string;
  videos: VideoEpisode[];
  trailers: TrailerInfo[];
  sourceAddonName?: string;
}

export interface ResolvedStream {
  id: string;
  addonName: string;
  name: string;
  title: string;
  url?: string;
  externalUrl?: string;
  infoHash?: string;
  kind: StreamKind;
  isDirectPlayable: boolean;
  isP2pPlayable: boolean;
  fileIdx?: number;
  trackers: string[];
  magnetUri?: string;
  requestHeaders: Record<string, string>;
}

export interface SubtitleTrack {
  id: string;
  addonName: string;
  url: string;
  lang: string;
  displayLang: string;
  isPortuguese: boolean;
}

export interface CatalogSection {
  key: string;
  addonName: string;
  addonBaseUrl: string;
  catalog: CatalogDescriptor;
  displayTitle: string;
  items: MetaItem[];
  isLoading: boolean;
  isLoadingMore: boolean;
  nextSkip: number;
  hasMore: boolean;
  errorMessage?: string;
  genreParam?: string;
}

export interface FavoriteItem {
  id: string;
  type: string;
  name: string;
  poster?: string;
  background?: string;
  releaseInfo?: string;
  imdbRating?: string;
}

export interface ContinueWatchingEntry {
  key: string;
  mediaId: string;
  mediaType: string;
  title: string;
  poster?: string;
  background?: string;
  episodeId?: string;
  season?: number;
  episode?: number;
  episodeTitle?: string;
  positionMs: number;
  durationMs: number;
  streamUrl?: string;
  streamInfoHash?: string;
  streamMagnetUri?: string;
  streamAddonName?: string;
  streamName?: string;
  streamTitle?: string;
  updatedAtMs: number;
}

export interface ViewingProfile {
  id: string;
  name: string;
  avatarId: ProfileAvatarId;
  themePreferences: ThemePreferences;
  favorites: FavoriteItem[];
  continueWatching: ContinueWatchingEntry[];
}

export interface AdvancedFilterState {
  typeFilter: TypeFilterOption;
  genre: GenreOption;
  year: YearFilterOption;
  sortBy: SortOption;
  fanMadeOnly: boolean;
}

export const DEFAULT_ADVANCED_FILTERS: AdvancedFilterState = {
  typeFilter: 'ALL',
  genre: 'ALL',
  year: 'ALL',
  sortBy: 'DEFAULT',
  fanMadeOnly: false,
};

export interface PlayerAdvancedSettings {
  autoPlayNextEpisode: boolean;
  showSkipIntroButton: boolean;
  preferredQuality: VideoQualityPref;
  keepScreenOn: boolean;
  subtitleSize: SubtitleSizePref;
  subtitleColor: SubtitleColorPref;
  subtitleBackground: SubtitleBgPref;
  wifiOnlyDownloads: boolean;
  dataSaverMode: boolean;
  parentalPin: string | null;
  lockAdultContent: boolean;
  lockAddonManager: boolean;
  interfaceLayout: InterfaceLayoutPref;
}

export const DEFAULT_ADVANCED_SETTINGS: PlayerAdvancedSettings = {
  autoPlayNextEpisode: true,
  showSkipIntroButton: true,
  preferredQuality: 'AUTO',
  keepScreenOn: true,
  subtitleSize: 'MEDIUM',
  subtitleColor: 'WHITE',
  subtitleBackground: 'SHADOW',
  wifiOnlyDownloads: true,
  dataSaverMode: false,
  parentalPin: null,
  lockAdultContent: false,
  lockAddonManager: false,
  interfaceLayout: 'AUTO',
};

export interface DownloadedItem {
  id: string;
  mediaId: string;
  mediaType: string;
  title: string;
  poster?: string;
  background?: string;
  episodeId?: string;
  season?: number;
  episode?: number;
  episodeTitle?: string;
  streamAddonName: string;
  qualityLabel: string;
  localFilePath: string;
  sourceUrl?: string;
  downloadedBytes: number;
  totalBytes: number;
  status: DownloadStatus;
  errorMessage?: string;
  createdAtMs: number;
}

export interface StorageBreakdown {
  cacheBytes: number;
  offlineDownloadsBytes: number;
}

export type GitHubUpdateState =
  | { kind: 'IDLE' }
  | { kind: 'CHECKING' }
  | { kind: 'UP_TO_DATE'; versionName: string; checkedUrl: string }
  | {
      kind: 'UPDATE_AVAILABLE';
      currentVersion: string;
      latestVersion: string;
      releaseNotes: string;
      releaseUrl: string;
    }
  | { kind: 'ERROR'; message: string };

export interface PairedAccount {
  uid: string;
  email?: string;
  displayName?: string;
  photoUrl?: string;
  syncToken?: string;
  syncId?: string;
}

export interface AddonConnectionTestState {
  isTesting: boolean;
  success: boolean | null;
  routeUsed?: string;
  catalogCount: number;
  streamCount: number;
  supportsStreams: boolean;
  message?: string;
}

export function isEpisodicMeta(meta: Pick<MetaItem, 'type'>): boolean {
  const t = meta.type.toLowerCase();
  return t === 'series' || t === 'anime';
}

export function isFeaturedBrAddon(addon: InstalledAddon): boolean {
  const hay = `${addon.manifest.id} ${addon.manifest.name} ${addon.manifestUrl}`.toLowerCase();
  return (
    hay.includes('fenixflix') ||
    hay.includes('fenix flix') ||
    hay.includes('fenixhub') ||
    hay.includes('kingcine') ||
    hay.includes('king cine') ||
    hay.includes('79-182-27-188.sslip.io') ||
    hay.includes('kydra')
  );
}

export function hasAddonResource(manifest: AddonManifest, name: string): boolean {
  return manifest.resources.some((r) => r.name.toLowerCase() === name.toLowerCase());
}

export function supportsAddonResource(
  manifest: AddonManifest,
  resourceName: string,
  type: string,
  itemId?: string,
): boolean {
  const matching = manifest.resources.filter(
    (r) => r.name.toLowerCase() === resourceName.toLowerCase(),
  );
  if (matching.length === 0) return false;
  return matching.some((res) => {
    const allowedTypes = res.types.length > 0 ? res.types : manifest.types;
    const typeOk =
      allowedTypes.length === 0 || allowedTypes.some((t) => t.toLowerCase() === type.toLowerCase());
    const prefixes = res.idPrefixes.length > 0 ? res.idPrefixes : manifest.idPrefixes;
    const prefixOk = !itemId || prefixes.length === 0 || prefixes.some((p) => itemId.startsWith(p));
    return typeOk && prefixOk;
  });
}

export function isAdultContentMeta(meta: MetaItem): boolean {
  const hay = [
    meta.name,
    meta.description ?? '',
    meta.sourceAddonName ?? '',
    ...(meta.genres ?? []),
  ]
    .join(' ')
    .toLowerCase();
  return [
    'adult',
    '+18',
    '18+',
    'xxx',
    'erotic',
    'erótico',
    'erotico',
    'hentai',
    'porn',
    'nsfw',
    'x-rated',
    'nc-17',
  ].some((kw) => hay.includes(kw));
}

export function extractYear(releaseInfo?: string): number | null {
  if (!releaseInfo) return null;
  const match = releaseInfo.match(/(19\d{2}|20\d{2})/);
  return match ? Number(match[1]) : null;
}

const GENRE_KEYWORDS: Record<GenreOption, string[]> = {
  ALL: [],
  ACTION: ['action', 'ação', 'acao', 'acción', 'accion', 'adventure'],
  COMEDY: ['comedy', 'comédia', 'comedia'],
  DRAMA: ['drama'],
  HORROR: ['horror', 'terror', 'thriller'],
  SCI_FI: ['sci-fi', 'science fiction', 'ficção', 'ficcao', 'ciencia ficción'],
  ANIME: ['anime', 'animation', 'animação', 'animacion', 'animación'],
  DOCUMENTARY: ['documentary', 'documentário', 'documentario', 'documental'],
};

export function countActiveFilters(f: AdvancedFilterState): number {
  return [
    f.typeFilter !== 'ALL',
    f.genre !== 'ALL',
    f.year !== 'ALL',
    f.sortBy !== 'DEFAULT',
    f.fanMadeOnly,
  ].filter(Boolean).length;
}

export function applyAdvancedFilters(
  items: MetaItem[],
  filters: AdvancedFilterState,
  defaultAddonNames: Set<string>,
): MetaItem[] {
  const filtered = items.filter((item) => {
    let typeOk = true;
    if (filters.typeFilter === 'MOVIE') {
      typeOk = item.type.toLowerCase() === 'movie';
    } else if (filters.typeFilter === 'SERIES') {
      typeOk = item.type.toLowerCase() === 'series';
    } else if (filters.typeFilter === 'ANIME') {
      typeOk =
        item.type.toLowerCase() === 'anime' ||
        item.genres.some((g) => {
          const gl = g.toLowerCase();
          return gl.includes('anime') || gl.includes('animation') || gl.includes('animação');
        });
    }

    let genreOk = true;
    if (filters.genre !== 'ALL') {
      const hay = [...item.genres, item.description ?? ''].join(' ').toLowerCase();
      genreOk = GENRE_KEYWORDS[filters.genre].some((kw) => hay.includes(kw));
    }

    let yearOk = true;
    if (filters.year !== 'ALL') {
      const y = extractYear(item.releaseInfo);
      if (y == null) {
        yearOk = false;
      } else {
        switch (filters.year) {
          case 'Y2026':
            yearOk = y === 2026;
            break;
          case 'Y2025':
            yearOk = y === 2025;
            break;
          case 'Y2024':
            yearOk = y === 2024;
            break;
          case 'Y2023':
            yearOk = y === 2023;
            break;
          case 'D2020S':
            yearOk = y >= 2020 && y <= 2029;
            break;
          case 'D2010S':
            yearOk = y >= 2010 && y <= 2019;
            break;
          case 'D2000S':
            yearOk = y >= 2000 && y <= 2009;
            break;
          case 'CLASSIC':
            yearOk = y < 2000;
            break;
        }
      }
    }

    let fanOk = true;
    if (filters.fanMadeOnly) {
      const src = item.sourceAddonName ?? '';
      const isCommunity = src.length > 0 && !defaultAddonNames.has(src);
      const hay = `${item.name} ${item.description ?? ''} ${item.genres.join(' ')}`.toLowerCase();
      const kwHit = ['fan film', 'fan edit', 'fan made', 'fan-made', 'fanmade', 'web series', 'short film', 'indie'].some(
        (kw) => hay.includes(kw),
      );
      fanOk = isCommunity || kwHit;
    }

    return typeOk && genreOk && yearOk && fanOk;
  });

  if (filters.sortBy === 'NEWEST') {
    return [...filtered].sort((a, b) => (extractYear(b.releaseInfo) ?? 0) - (extractYear(a.releaseInfo) ?? 0));
  }
  if (filters.sortBy === 'RATING') {
    return [...filtered].sort(
      (a, b) => (parseFloat(b.imdbRating ?? '0') || 0) - (parseFloat(a.imdbRating ?? '0') || 0),
    );
  }
  if (filters.sortBy === 'TITLE_ASC') {
    return [...filtered].sort((a, b) => a.name.toLowerCase().localeCompare(b.name.toLowerCase()));
  }
  return filtered;
}

export function buildContinueWatchingKey(
  mediaType: string,
  mediaId: string,
  season?: number,
  episode?: number,
): string {
  return season != null && episode != null
    ? `${mediaType}:${mediaId}:S${season}E${episode}`
    : `${mediaType}:${mediaId}`;
}

export function buildDownloadId(
  mediaType: string,
  mediaId: string,
  season?: number,
  episode?: number,
): string {
  return `${mediaType}_${mediaId}_${season ?? 0}_${episode ?? 0}`.replace(/[^a-zA-Z0-9._-]/g, '_');
}

export function resolveEpisodeStreamId(meta: MetaItem, ep: VideoEpisode): string {
  if (meta.id.startsWith('tt')) {
    return `${meta.id}:${ep.season}:${ep.episode}`;
  }
  return ep.id;
}

export function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 B';
  if (bytes >= 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024 * 1024)).toFixed(2)} GB`;
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  if (bytes >= 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${bytes} B`;
}

export function formatDuration(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return '0:00';
  const totalSec = Math.floor(ms / 1000);
  const h = Math.floor(totalSec / 3600);
  const m = Math.floor((totalSec % 3600) / 60);
  const s = totalSec % 60;
  if (h > 0) return `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  return `${m}:${String(s).padStart(2, '0')}`;
}

export function sanitizeExternalUrl(raw?: string | null): string | null {
  if (!raw) return null;
  const trimmed = raw.trim();
  if (!trimmed) return null;
  if (/^(https?:\/\/|magnet:\?|vlc:\/\/|outplayer:\/\/|infuse:\/\/)/i.test(trimmed)) {
    return trimmed;
  }
  return null;
}

export function createDefaultProfile(id = 'profile_main', name = 'Principal'): ViewingProfile {
  return {
    id,
    name,
    avatarId: 'movie',
    themePreferences: { ...DEFAULT_THEME_PREFS },
    favorites: [],
    continueWatching: [],
  };
}
