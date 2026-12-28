import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { App as CapApp } from '@capacitor/app';
import { Haptics, ImpactStyle } from '@capacitor/haptics';
import { SplashScreen } from '@capacitor/splash-screen';
import { StatusBar, Style } from '@capacitor/status-bar';
import { Capacitor } from '@capacitor/core';
import { User } from 'firebase/auth';
import {
  Home,
  Film,
  Tv,
  Sparkles,
  Users,
  Download,
  Search,
  Settings,
  Puzzle,
  X,
  ArrowUpCircle,
  ExternalLink,
  RefreshCw,
} from 'lucide-react';
import {
  APP_VERSION,
  AddonConnectionTestState,
  AdvancedFilterState,
  AppLanguage,
  AuthSessionMode,
  CINEMETA_MANIFEST_URL,
  CatalogSection,
  ContinueWatchingEntry,
  DEFAULT_ADVANCED_FILTERS,
  DEFAULT_ADVANCED_SETTINGS,
  DEFAULT_GITHUB_VERSION_JSON_URL,
  DEFAULT_THEME_PREFS,
  DownloadedItem,
  GitHubUpdateState,
  HomeFilter,
  InstalledAddon,
  MAX_CONTINUE_WATCHING,
  MAX_FAVORITES,
  MetaItem,
  PROFILE_AVATARS,
  PairedAccount,
  PlayerAdvancedSettings,
  ResolvedStream,
  SubtitleTrack,
  ThemePreferences,
  VideoEpisode,
  ViewingProfile,
  applyAdvancedFilters,
  buildContinueWatchingKey,
  createDefaultProfile,
  isAdultContentMeta,
  isEpisodicMeta,
  resolveEpisodeStreamId,
} from './types/models';
import { getStrings } from './i18n/strings';
import { StremioApiClient, createDefaultAddons } from './services/stremioApi';
import { storage } from './services/storage';
import {
  approvePairingFromPhone,
  createTvPairingSession,
  deletePairingSession,
  generatePairingCode,
  observeAuthUser,
  observeCloudAppData,
  observePairingSession,
  observeSyncVault,
  pullCloudAppData,
  pushCloudAppData,
  signInWithGoogleWeb,
  signOutAccount,
} from './services/firebase';
import {
  removeOfflineDownload,
  resolveOfflinePlaybackUrl,
  startOfflineDownload,
} from './services/downloads';
import { applyThemeCssVars } from './utils/theme';
import { buildSectionsForFilter, searchAllAddons } from './utils/catalogLoader';
import { PairingCodeScreen, WelcomeAuthScreen } from './components/AuthScreens';
import { ProfilePicker } from './components/ProfilePicker';
import {
  AdvancedFilterBar,
  CatalogCarouselSection,
  ContinueWatchingRow,
  FavoritesRow,
  MediaPosterCard,
  RotatingHeroBanner,
} from './components/CatalogComponents';
import { MediaDetailModal } from './components/MediaDetailModal';
import { VideoPlayerModal } from './components/VideoPlayerModal';
import { AddonManagerModal } from './components/AddonManagerModal';
import { DownloadsView } from './components/DownloadsView';
import { SettingsModal } from './components/SettingsModal';
import { TrailerModal } from './components/TrailerModal';

const tapHaptic = () => {
  if (Capacitor.isNativePlatform()) {
    Haptics.impact({ style: ImpactStyle.Light }).catch(() => {});
  }
};

export const App: React.FC = () => {
  const apiRef = useRef<StremioApiClient>(new StremioApiClient());
  const [hydrated, setHydrated] = useState(false);

  // Auth & Profile state
  const [authUser, setAuthUser] = useState<User | null>(null);
  const [pairedAccount, setPairedAccount] = useState<PairedAccount | null>(null);
  const [isGuest, setIsGuest] = useState(false);
  const [authMode, setAuthMode] = useState<AuthSessionMode>('UNDECIDED');
  const [authError, setAuthError] = useState<string | null>(null);
  const [isSigningIn, setIsSigningIn] = useState(false);
  const [showPairing, setShowPairing] = useState(false);
  const [pairingCode, setPairingCode] = useState('');
  const [pairingMsg, setPairingMsg] = useState('Aguardando aprovação...');
  const [profilePicked, setProfilePicked] = useState(false);

  // App state
  const [addons, setAddons] = useState<InstalledAddon[]>([]);
  const [profiles, setProfiles] = useState<ViewingProfile[]>([createDefaultProfile()]);
  const [activeProfileId, setActiveProfileId] = useState('profile_main');
  const [language, setLanguage] = useState<AppLanguage>('pt-BR');
  const [theme, setTheme] = useState<ThemePreferences>(DEFAULT_THEME_PREFS);
  const [settings, setSettings] = useState<PlayerAdvancedSettings>(DEFAULT_ADVANCED_SETTINGS);
  const [useCorsProxy, setUseCorsProxy] = useState(false);
  const [corsProxyPrefix, setCorsProxyPrefix] = useState('');
  const [downloads, setDownloads] = useState<DownloadedItem[]>([]);
  const [githubUpdateUrl, setGithubUpdateUrl] = useState(DEFAULT_GITHUB_VERSION_JSON_URL);
  const [updateState, setUpdateState] = useState<GitHubUpdateState>({ kind: 'IDLE' });
  const [dismissUpdateBanner, setDismissUpdateBanner] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  // Navigation & catalog state
  const [activeFilter, setActiveFilter] = useState<HomeFilter>('HOME');
  const [sections, setSections] = useState<CatalogSection[]>([]);
  const [advancedFilters, setAdvancedFilters] = useState<AdvancedFilterState>(DEFAULT_ADVANCED_FILTERS);
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<MetaItem[]>([]);
  const [isSearching, setIsSearching] = useState(false);

  // Modals & Detail / Player
  const [showAddons, setShowAddons] = useState(false);
  const [showSettings, setShowSettings] = useState(false);
  const [selectedMeta, setSelectedMeta] = useState<MetaItem | null>(null);
  const [isLoadingMeta, setIsLoadingMeta] = useState(false);
  const [showingSources, setShowingSources] = useState(false);
  const [selectedEpisode, setSelectedEpisode] = useState<VideoEpisode | null>(null);
  const [streams, setStreams] = useState<ResolvedStream[]>([]);
  const [isLoadingStreams, setIsLoadingStreams] = useState(false);
  const [streamsQueriedCount, setStreamsQueriedCount] = useState(0);
  const [streamsError, setStreamsError] = useState<string | null>(null);
  const [subtitles, setSubtitles] = useState<SubtitleTrack[]>([]);
  const [selectedSubtitle, setSelectedSubtitle] = useState<SubtitleTrack | null>(null);
  const [trailerSource, setTrailerSource] = useState<string | null>(null);

  const [playerState, setPlayerState] = useState<{
    title: string;
    subtitleLabel?: string;
    playbackUrl: string;
    isHls: boolean;
    initialPosMs: number;
    meta: MetaItem;
    episode: VideoEpisode | null;
    stream?: ResolvedStream;
    initialSubtitle: SubtitleTrack | null;
  } | null>(null);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    window.setTimeout(() => setToast((cur) => (cur === msg ? null : cur)), 3200);
  }, []);

  const strings = useMemo(() => getStrings(language), [language]);
  const activeProfile = useMemo(
    () => profiles.find((p) => p.id === activeProfileId) ?? profiles[0],
    [profiles, activeProfileId],
  );
  const defaultAddonNames = useMemo(
    () => new Set(createDefaultAddons().map((a) => a.manifest.name)),
    [],
  );

  // Initial local hydration + Capacitor setup + silent GitHub update check
  useEffect(() => {
    let alive = true;
    (async () => {
      const [
        savedAddons,
        savedProfiles,
        savedProfileId,
        savedLang,
        savedTheme,
        savedCors,
        savedSettings,
        savedDownloads,
        savedPaired,
        savedGhUrl,
        savedGuest,
      ] = await Promise.all([
        storage.loadAddons(),
        storage.loadProfiles(),
        storage.loadActiveProfileId(),
        storage.loadLanguage(),
        storage.loadTheme(),
        storage.loadCors(),
        storage.loadAdvancedSettings(),
        storage.loadDownloads(),
        storage.loadPairedAccount(),
        storage.loadGitHubUrl(),
        storage.loadGuestMode(),
      ]);
      if (!alive) return;
      apiRef.current.useCorsProxy = savedCors.enabled;
      apiRef.current.corsProxyPrefix = savedCors.prefix;
      setAddons(savedAddons);
      setProfiles(savedProfiles);
      setActiveProfileId(savedProfileId);
      setLanguage(savedLang);
      setTheme(savedTheme);
      setUseCorsProxy(savedCors.enabled);
      setCorsProxyPrefix(savedCors.prefix);
      setSettings(savedSettings);
      setDownloads(savedDownloads);
      setPairedAccount(savedPaired);
      setGithubUpdateUrl(savedGhUrl);
      setIsGuest(savedGuest);
      if (savedPaired) setAuthMode('PAIRED_TV');
      else if (savedGuest) setAuthMode('GUEST');
      setHydrated(true);

      // Silent GitHub versao.json check
      apiRef.current.checkGitHubUpdate(savedGhUrl, APP_VERSION).then((st) => {
        if (alive) setUpdateState(st);
      });

      // Refresh manifests in background for catalog-less seeded addons (Fênix, King Cine, Kydra)
      savedAddons
        .filter((a) => a.isEnabled && a.manifest.catalogs.length === 0 && !a.manifestUrl.includes('opensubtitles'))
        .forEach((a) => {
          apiRef.current
            .fetchManifest(a.manifestUrl)
            .then((fresh) => {
              if (!alive) return;
              setAddons((prev) => {
                const updated = prev.map((x) =>
                  x.manifestUrl === a.manifestUrl
                    ? { ...x, baseUrl: fresh.baseUrl, manifest: fresh.manifest }
                    : x,
                );
                storage.saveAddons(updated);
                return updated;
              });
            })
            .catch(() => {});
        });

      if (Capacitor.isNativePlatform()) {
        SplashScreen.hide().catch(() => {});
        StatusBar.setStyle({ style: savedTheme.isDarkMode ? Style.Dark : Style.Light }).catch(() => {});
      }
    })();

    const unsubAuth = observeAuthUser((user) => {
      setAuthUser(user);
      if (user) {
        setAuthMode('GOOGLE');
        storage.saveGuestMode(false);
        setIsGuest(false);
      }
    });

    return () => {
      alive = false;
      unsubAuth();
    };
  }, []);

  // Deep link handler for cinestream://pair?code=...
  useEffect(() => {
    const handlePromise = CapApp.addListener('appUrlOpen', ({ url }) => {
      if (url.startsWith('cinestream://pair')) {
        try {
          const parsed = new URL(url);
          const code = parsed.searchParams.get('code');
          if (code && authUser) {
            approvePairingFromPhone(code, authUser)
              .then(() => showToast(`Aparelho ${code} conectado!`))
              .catch((e: Error) => showToast(e.message));
          } else if (code) {
            showToast(`Código ${code} detectado. Entre com Google para aprovar.`);
          }
        } catch {
          // ignore malformed deep link
        }
      }
    });
    return () => {
      handlePromise.then((h) => h.remove()).catch(() => {});
    };
  }, [authUser, showToast]);

  // Apply theme CSS vars dynamically
  useEffect(() => {
    const effective = activeProfile?.themePreferences ?? theme;
    applyThemeCssVars(effective);
    if (Capacitor.isNativePlatform()) {
      StatusBar.setStyle({ style: effective.isDarkMode ? Style.Dark : Style.Light }).catch(() => {});
    }
  }, [activeProfile, theme]);

  // Cloud Sync pull + live listener
  const applyCloudState = useCallback((cloud: Partial<Parameters<typeof pushCloudAppData>[1]>) => {
    if (cloud.addons && cloud.addons.length > 0) {
      setAddons(cloud.addons);
      storage.saveAddons(cloud.addons);
    }
    if (cloud.profiles && cloud.profiles.length > 0) {
      setProfiles(cloud.profiles);
      storage.saveProfiles(cloud.profiles);
    }
    if (cloud.activeProfileId) {
      setActiveProfileId(cloud.activeProfileId);
      storage.saveActiveProfileId(cloud.activeProfileId);
    }
    if (cloud.languageCode) {
      setLanguage(cloud.languageCode);
      storage.saveLanguage(cloud.languageCode);
    }
    if (cloud.themeColors) {
      setTheme(cloud.themeColors);
      storage.saveTheme(cloud.themeColors);
    }
    if (cloud.settings) {
      setSettings((prev) => {
        const merged = { ...prev, ...cloud.settings };
        storage.saveAdvancedSettings(merged);
        return merged;
      });
    }
    if (typeof cloud.useCorsProxy === 'boolean') {
      const prefix = cloud.corsProxyPrefix ?? '';
      setUseCorsProxy(cloud.useCorsProxy);
      setCorsProxyPrefix(prefix);
      apiRef.current.useCorsProxy = cloud.useCorsProxy;
      apiRef.current.corsProxyPrefix = prefix;
      storage.saveCors(cloud.useCorsProxy, prefix);
    }
  }, []);

  useEffect(() => {
    const uid = authUser?.uid;
    if (uid) {
      pullCloudAppData(uid)
        .then((d) => d && applyCloudState(d))
        .catch(() => {});
      return observeCloudAppData(uid, (d) => applyCloudState(d));
    }
    if (pairedAccount?.syncId) {
      return observeSyncVault(pairedAccount.syncId, (d) => applyCloudState(d));
    }
  }, [authUser?.uid, pairedAccount?.syncId, applyCloudState]);

  const pushStateIfCloud = useCallback(
    async (overrides?: { addons?: InstalledAddon[]; profiles?: ViewingProfile[]; activeProfileId?: string }) => {
      if (!authUser) return;
      await pushCloudAppData(authUser.uid, {
        languageCode: language,
        useCorsProxy,
        corsProxyPrefix,
        activeProfileId: overrides?.activeProfileId ?? activeProfileId,
        addons: overrides?.addons ?? addons,
        profiles: overrides?.profiles ?? profiles,
        settings,
      }).catch(() => {});
    },
    [authUser, language, useCorsProxy, corsProxyPrefix, activeProfileId, addons, profiles, settings],
  );

  // Pairing listener
  useEffect(() => {
    if (!showPairing || !pairingCode) return;
    setPairingMsg('Gerando código seguro...');
    createTvPairingSession(pairingCode)
      .then(() => setPairingMsg('Aguardando aprovação no outro dispositivo...'))
      .catch((e: Error) => setPairingMsg(`Erro: ${e.message}`));

    const unsub = observePairingSession(pairingCode, {
      onApproved: (acc) => {
        setPairedAccount(acc);
        storage.savePairedAccount(acc);
        setAuthMode('PAIRED_TV');
        setShowPairing(false);
        showToast('Conta conectada com sucesso!');
      },
      onExpired: () => setPairingMsg('Código expirado. Gere um novo código.'),
      onError: (msg) => setPairingMsg(`Erro: ${msg}`),
    });
    return () => unsub();
  }, [showPairing, pairingCode, showToast]);

  // Catalog loading per active tab
  const loadSectionData = useCallback(async (sec: CatalogSection, skip = 0) => {
    try {
      const items = await apiRef.current.fetchCatalog({
        baseUrl: sec.addonBaseUrl,
        type: sec.catalog.type,
        catalogId: sec.catalog.id,
        genre: sec.genreParam,
        skip,
        sourceAddonName: sec.addonName,
      });
      setSections((prev) =>
        prev.map((s) => {
          if (s.key !== sec.key) return s;
          const merged = skip === 0 ? items : [...s.items, ...items];
          const seen = new Set<string>();
          const deduped = merged.filter((m) => {
            const k = `${m.type}:${m.id}`;
            if (seen.has(k)) return false;
            seen.add(k);
            return true;
          });
          return {
            ...s,
            items: deduped,
            isLoading: false,
            isLoadingMore: false,
            nextSkip: skip + items.length,
            hasMore: items.length >= 12,
            errorMessage: undefined,
          };
        }),
      );
    } catch (err) {
      setSections((prev) =>
        prev.map((s) =>
          s.key === sec.key
            ? {
                ...s,
                isLoading: false,
                isLoadingMore: false,
                errorMessage: err instanceof Error ? err.message : 'Erro ao carregar catálogo.',
              }
            : s,
        ),
      );
    }
  }, []);

  useEffect(() => {
    if (!hydrated || activeFilter === 'DOWNLOADS' || !profilePicked) return;
    const built = buildSectionsForFilter(addons, activeFilter, language);
    setSections(built);
    built.forEach((sec) => {
      loadSectionData(sec, 0);
    });
  }, [hydrated, addons, activeFilter, language, profilePicked, loadSectionData]);

  // Filtered sections & hero pool
  const visibleSections = useMemo(() => {
    return sections.map((sec) => {
      const noAdult = settings.lockAdultContent ? sec.items.filter((i) => !isAdultContentMeta(i)) : sec.items;
      return { ...sec, items: applyAdvancedFilters(noAdult, advancedFilters, defaultAddonNames) };
    });
  }, [sections, settings.lockAdultContent, advancedFilters, defaultAddonNames]);

  const heroPool = useMemo(() => {
    const flat = visibleSections.flatMap((s) => s.items);
    return flat.filter((i) => Boolean(i.background || i.poster)).slice(0, 8);
  }, [visibleSections]);

  // Search
  const runSearch = async (e?: React.FormEvent) => {
    e?.preventDefault();
    const q = searchQuery.trim();
    if (!q) return;
    setIsSearching(true);
    const res = await searchAllAddons(apiRef.current, addons, q);
    setSearchResults(settings.lockAdultContent ? res.filter((i) => !isAdultContentMeta(i)) : res);
    setIsSearching(false);
  };

  // Detail & Sources
  const openMetaDetail = async (item: MetaItem) => {
    tapHaptic();
    setSelectedMeta(item);
    setShowingSources(false);
    setSelectedEpisode(null);
    setStreams([]);
    setSubtitles([]);
    setSelectedSubtitle(null);
    setIsLoadingMeta(true);
    const rich = await apiRef.current.fetchRichMeta(addons, item.type, item.id, item.sourceAddonName);
    if (rich) {
      setSelectedMeta((cur) => (cur && cur.id === item.id ? { ...item, ...rich } : cur));
    }
    setIsLoadingMeta(false);
  };

  const fetchSourcesForTarget = async (meta: MetaItem, ep: VideoEpisode | null) => {
    setSelectedEpisode(ep);
    setShowingSources(true);
    setIsLoadingStreams(true);
    setStreams([]);
    setStreamsError(null);
    setSubtitles([]);
    setSelectedSubtitle(null);

    const targetId = ep ? resolveEpisodeStreamId(meta, ep) : meta.id;
    const res = await apiRef.current.fetchAllStreams(addons, meta.type, targetId);
    setStreams(res.streams);
    setStreamsQueriedCount(res.queriedCount);
    if (!res.hadSuccess && res.lastError) setStreamsError(res.lastError);
    setIsLoadingStreams(false);

    // Fetch subtitles in background from enabled subtitle addons
    const subAddons = addons.filter(
      (a) => a.isEnabled && a.manifest.resources.some((r) => r.name.toLowerCase() === 'subtitles'),
    );
    if (subAddons.length > 0 && targetId.startsWith('tt')) {
      Promise.allSettled(
        subAddons.map((a) => apiRef.current.fetchSubtitles(a.baseUrl, meta.type, targetId, a.manifest.name)),
      ).then((settled) => {
        const list = settled.flatMap((r) => (r.status === 'fulfilled' ? r.value : []));
        setSubtitles(list);
        const autoPt = list.find((s) => s.isPortuguese);
        if (autoPt) setSelectedSubtitle(autoPt);
      });
    }
  };

  const saveProgress = useCallback(
    (posMs: number, durMs: number) => {
      if (!playerState || !activeProfile) return;
      const key = buildContinueWatchingKey(
        playerState.meta.type,
        playerState.meta.id,
        playerState.episode?.season,
        playerState.episode?.episode,
      );
      const entry: ContinueWatchingEntry = {
        key,
        mediaId: playerState.meta.id,
        mediaType: playerState.meta.type,
        title: playerState.meta.name,
        poster: playerState.meta.poster,
        background: playerState.meta.background,
        episodeId: playerState.episode?.id,
        season: playerState.episode?.season,
        episode: playerState.episode?.episode,
        episodeTitle: playerState.episode?.title,
        positionMs: posMs,
        durationMs: durMs,
        streamUrl: playerState.playbackUrl,
        streamAddonName: playerState.stream?.addonName,
        streamName: playerState.stream?.name,
        updatedAtMs: Date.now(),
      };
      setProfiles((prev) => {
        const updated = prev.map((p) => {
          if (p.id !== activeProfile.id) return p;
          const cw = [entry, ...p.continueWatching.filter((c) => c.key !== key)].slice(
            0,
            MAX_CONTINUE_WATCHING,
          );
          return { ...p, continueWatching: cw };
        });
        storage.saveProfiles(updated);
        return updated;
      });
    },
    [playerState, activeProfile],
  );

  const toggleFavorite = () => {
    if (!selectedMeta || !activeProfile) return;
    tapHaptic();
    setProfiles((prev) => {
      const updated = prev.map((p) => {
        if (p.id !== activeProfile.id) return p;
        const exists = p.favorites.some((f) => f.id === selectedMeta.id && f.type === selectedMeta.type);
        const favs = exists
          ? p.favorites.filter((f) => !(f.id === selectedMeta.id && f.type === selectedMeta.type))
          : [
              {
                id: selectedMeta.id,
                type: selectedMeta.type,
                name: selectedMeta.name,
                poster: selectedMeta.poster,
                background: selectedMeta.background,
                releaseInfo: selectedMeta.releaseInfo,
                imdbRating: selectedMeta.imdbRating,
              },
              ...p.favorites,
            ].slice(0, MAX_FAVORITES);
        return { ...p, favorites: favs };
      });
      storage.saveProfiles(updated);
      pushStateIfCloud({ profiles: updated });
      return updated;
    });
  };

  // Next episode resolver
  const nextEpisode = useMemo(() => {
    if (!playerState?.episode || !isEpisodicMeta(playerState.meta)) return null;
    const sorted = [...playerState.meta.videos].sort((a, b) =>
      a.season !== b.season ? a.season - b.season : a.episode - b.episode,
    );
    const idx = sorted.findIndex((e) => e.id === playerState.episode!.id);
    return idx >= 0 && idx + 1 < sorted.length ? sorted[idx + 1] : null;
  }, [playerState]);

  const handlePlayStream = (stream: ResolvedStream, sub: SubtitleTrack | null) => {
    if (!selectedMeta || !stream.url) return;
    tapHaptic();
    const cwKey = buildContinueWatchingKey(
      selectedMeta.type,
      selectedMeta.id,
      selectedEpisode?.season,
      selectedEpisode?.episode,
    );
    const existingCw = activeProfile?.continueWatching.find((c) => c.key === cwKey);
    setPlayerState({
      title: selectedMeta.name,
      subtitleLabel: selectedEpisode
        ? `T${selectedEpisode.season}:E${selectedEpisode.episode} • ${stream.addonName}`
        : stream.addonName,
      playbackUrl: stream.url,
      isHls: stream.kind === 'HLS',
      initialPosMs: existingCw?.positionMs ?? 0,
      meta: selectedMeta,
      episode: selectedEpisode,
      stream,
      initialSubtitle: sub,
    });
  };

  const handlePlayOffline = (dl: DownloadedItem) => {
    setPlayerState({
      title: dl.title,
      subtitleLabel: 'Reprodução Offline',
      playbackUrl: resolveOfflinePlaybackUrl(dl),
      isHls: false,
      initialPosMs: 0,
      meta: {
        id: dl.mediaId,
        type: dl.mediaType,
        name: dl.title,
        poster: dl.poster,
        background: dl.background,
        genres: [],
        cast: [],
        director: [],
        videos: [],
        trailers: [],
      },
      episode: null,
      initialSubtitle: null,
    });
  };

  const handleGoogleSignIn = async () => {
    setIsSigningIn(true);
    setAuthError(null);
    try {
      await signInWithGoogleWeb();
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'Não foi possível concluir o login Google neste ambiente.');
    } finally {
      setIsSigningIn(false);
    }
  };

  const handleSignOut = async () => {
    await signOutAccount().catch(() => {});
    await storage.savePairedAccount(null);
    await storage.saveGuestMode(false);
    setAuthUser(null);
    setPairedAccount(null);
    setIsGuest(false);
    setAuthMode('UNDECIDED');
    setProfilePicked(false);
    setShowSettings(false);
  };

  const handleInstallAddon = async (url: string): Promise<{ ok: boolean; message: string }> => {
    try {
      const fresh = await apiRef.current.fetchManifest(url);
      const exists = addons.some((a) => a.manifestUrl.toLowerCase() === fresh.manifestUrl.toLowerCase());
      const nextAddons = exists
        ? addons.map((a) =>
            a.manifestUrl.toLowerCase() === fresh.manifestUrl.toLowerCase()
              ? { ...a, baseUrl: fresh.baseUrl, manifest: fresh.manifest, isEnabled: true }
              : a,
          )
        : [
            ...addons,
            {
              manifestUrl: fresh.manifestUrl,
              baseUrl: fresh.baseUrl,
              manifest: fresh.manifest,
              isEnabled: true,
              isDefault: false,
            },
          ];
      setAddons(nextAddons);
      storage.saveAddons(nextAddons);
      pushStateIfCloud({ addons: nextAddons });
      return { ok: true, message: `${fresh.manifest.name} v${fresh.manifest.version} instalado!` };
    } catch (err) {
      return { ok: false, message: err instanceof Error ? err.message : 'Falha ao ler manifest.json.' };
    }
  };

  const navItems: { id: HomeFilter; label: string; icon: React.ReactNode }[] = [
    { id: 'HOME', label: strings.navHome, icon: <Home size={20} /> },
    { id: 'MOVIES', label: strings.navMovies, icon: <Film size={20} /> },
    { id: 'SERIES', label: strings.navSeries, icon: <Tv size={20} /> },
    { id: 'ANIMES', label: strings.navAnimes, icon: <Sparkles size={20} /> },
    { id: 'FAN_MADE', label: strings.navFanMade, icon: <Users size={20} /> },
    { id: 'DOWNLOADS', label: strings.navDownloads, icon: <Download size={20} /> },
  ];

  // Loading Splash
  if (!hydrated) {
    return (
      <div
        style={{
          minHeight: '100dvh',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 14,
          background: 'var(--cs-bg)',
        }}
      >
        <img src="./icons/cinestream-icon.jpg" alt="CineStream" style={{ width: 72, height: 72, borderRadius: 18 }} />
        <span className="cs-spinner" />
      </div>
    );
  }

  // Pairing Screen
  if (showPairing) {
    return (
      <PairingCodeScreen
        code={pairingCode}
        statusMessage={pairingMsg}
        isWaiting={true}
        onRefreshCode={() => {
          deletePairingSession(pairingCode);
          setPairingCode(generatePairingCode());
        }}
        onCancel={() => {
          deletePairingSession(pairingCode);
          setShowPairing(false);
        }}
      />
    );
  }

  // Auth Gate
  if (authMode === 'UNDECIDED') {
    return (
      <WelcomeAuthScreen
        isSigningIn={isSigningIn}
        error={authError}
        onGoogleSignIn={handleGoogleSignIn}
        onPairWithCode={() => {
          setPairingCode(generatePairingCode());
          setShowPairing(true);
        }}
        onContinueGuest={() => {
          setIsGuest(true);
          storage.saveGuestMode(true);
          setAuthMode('GUEST');
        }}
      />
    );
  }

  // Profile Picker Gate
  if (!profilePicked) {
    const label =
      authUser?.email ??
      (pairedAccount ? `Pareado: ${pairedAccount.displayName ?? pairedAccount.email ?? pairedAccount.uid}` : 'Modo Convidado Local');
    return (
      <ProfilePicker
        profiles={profiles}
        accountLabel={label}
        onSelectProfile={(id) => {
          setActiveProfileId(id);
          storage.saveActiveProfileId(id);
          setProfilePicked(true);
        }}
        onSaveProfile={(saved) => {
          const next = profiles.some((p) => p.id === saved.id)
            ? profiles.map((p) => (p.id === saved.id ? saved : p))
            : [...profiles, saved];
          setProfiles(next);
          storage.saveProfiles(next);
          pushStateIfCloud({ profiles: next });
        }}
        onDeleteProfile={(id) => {
          const next = profiles.filter((p) => p.id !== id);
          if (next.length === 0) return;
          setProfiles(next);
          storage.saveProfiles(next);
          if (activeProfileId === id) setActiveProfileId(next[0].id);
          pushStateIfCloud({ profiles: next });
        }}
        onSwitchAccount={handleSignOut}
      />
    );
  }

  const avatar = PROFILE_AVATARS.find((a) => a.id === activeProfile?.avatarId) ?? PROFILE_AVATARS[0];
  const isFavSelected =
    selectedMeta != null &&
    activeProfile?.favorites.some((f) => f.id === selectedMeta.id && f.type === selectedMeta.type);
  const layoutClass =
    settings.interfaceLayout === 'IPHONE'
      ? 'force-iphone'
      : settings.interfaceLayout === 'IPAD'
      ? 'force-ipad'
      : '';

  return (
    <div className={`cs-app-shell ${layoutClass}`}>
      {/* iPad Sidebar Navigation Rail */}
      <aside className="cs-sidebar" aria-label="Navegação lateral">
        <div className="cs-brand" style={{ padding: '4px 6px 14px' }}>
          <img src="./icons/cinestream-icon.jpg" alt="CineStream" className="cs-brand-logo" />
          <div style={{ display: 'flex', flexDirection: 'column' }}>
            <span className="cs-brand-title">CineStream</span>
            <span style={{ fontSize: 10.5, color: 'var(--cs-text-muted)' }}>iPad &amp; iPhone • v{APP_VERSION}</span>
          </div>
        </div>

        {navItems.map((item) => (
          <button
            key={item.id}
            type="button"
            className={`cs-pill ${activeFilter === item.id ? 'active' : ''}`}
            style={{ width: '100%', justifyContent: 'flex-start', borderRadius: 12 }}
            onClick={() => {
              tapHaptic();
              setActiveFilter(item.id);
              setSearchOpen(false);
            }}
          >
            {item.icon}
            <span>{item.label}</span>
          </button>
        ))}

        <div style={{ marginTop: 'auto', display: 'flex', flexDirection: 'column', gap: 8 }}>
          <button
            type="button"
            className="cs-pill"
            style={{ width: '100%', justifyContent: 'flex-start', borderRadius: 12 }}
            onClick={() => setShowAddons(true)}
          >
            <Puzzle size={18} /> {strings.myAddons} ({addons.filter((a) => a.isEnabled).length})
          </button>
          <button
            type="button"
            className="cs-pill"
            style={{ width: '100%', justifyContent: 'flex-start', borderRadius: 12 }}
            onClick={() => setShowSettings(true)}
          >
            <Settings size={18} /> {strings.settingsTitle}
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main className="cs-main-column">
        {/* Sticky Top Header */}
        <header className="cs-header">
          <div className="cs-header-row">
            <div className="cs-brand">
              <img src="./icons/cinestream-icon.jpg" alt="CineStream" className="cs-brand-logo" />
              <div>
                <div className="cs-brand-title">CineStream</div>
              </div>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <button
                type="button"
                className="cs-icon-btn"
                aria-label="Pesquisar"
                onClick={() => setSearchOpen((v) => !v)}
              >
                {searchOpen ? <X size={19} /> : <Search size={19} />}
              </button>
              <button
                type="button"
                className="cs-icon-btn"
                aria-label={strings.myAddons}
                onClick={() => setShowAddons(true)}
              >
                <Puzzle size={18} />
                <span className="cs-badge-dot">{addons.filter((a) => a.isEnabled).length}</span>
              </button>
              <button
                type="button"
                className="cs-icon-btn"
                aria-label={strings.settingsTitle}
                onClick={() => setShowSettings(true)}
              >
                <Settings size={18} />
              </button>
              <button
                type="button"
                className="cs-icon-btn"
                aria-label="Trocar perfil"
                onClick={() => setProfilePicked(false)}
                style={{ fontSize: 18, borderColor: activeProfile?.themePreferences.accentColor }}
              >
                {avatar.emoji}
              </button>
            </div>
          </div>

          {searchOpen && (
            <form onSubmit={runSearch} style={{ display: 'flex', gap: 8, marginTop: 10 }}>
              <input
                className="cs-input"
                autoFocus
                placeholder={strings.searchPlaceholder}
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
              />
              <button type="submit" className="cs-btn-primary">
                Buscar
              </button>
            </form>
          )}
        </header>

        {/* Official GitHub Update Banner */}
        {updateState.kind === 'UPDATE_AVAILABLE' && !dismissUpdateBanner && (
          <div className="cs-banner">
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <ArrowUpCircle size={20} color="var(--cs-primary)" />
                <strong style={{ fontSize: 14 }}>
                  Nova versão v{updateState.latestVersion} disponível!
                </strong>
              </div>
              <button
                type="button"
                className="cs-icon-btn"
                style={{ width: 34, height: 34, minHeight: 34 }}
                onClick={() => setDismissUpdateBanner(true)}
                aria-label="Fechar aviso"
              >
                <X size={16} />
              </button>
            </div>
            {updateState.releaseNotes && (
              <p style={{ margin: 0, fontSize: 12.5, color: 'var(--cs-text-soft)' }}>
                {updateState.releaseNotes}
              </p>
            )}
            <a
              href={updateState.releaseUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="cs-btn-primary"
              style={{ textDecoration: 'none', alignSelf: 'flex-start' }}
            >
              <ExternalLink size={16} /> Atualizar Agora
            </a>
          </div>
        )}

        {/* Search Results View */}
        {searchOpen && searchQuery.trim().length > 0 && (searchResults.length > 0 || isSearching) ? (
          <section className="cs-section">
            <div className="cs-section-header">
              <h2 className="cs-section-title">
                {isSearching ? strings.searchSearching : strings.searchResultsTitle(searchQuery)}
              </h2>
            </div>
            {isSearching ? (
              <div style={{ display: 'flex', justifyContent: 'center', padding: 36 }}>
                <span className="cs-spinner" />
              </div>
            ) : (
              <div className="cs-grid">
                {searchResults.map((item) => (
                  <MediaPosterCard key={`${item.type}_${item.id}`} item={item} onClick={openMetaDetail} />
                ))}
              </div>
            )}
          </section>
        ) : activeFilter === 'DOWNLOADS' ? (
          <DownloadsView
            downloads={downloads}
            onPlay={handlePlayOffline}
            onRemove={async (item) => setDownloads(await removeOfflineDownload(item, downloads))}
          />
        ) : (
          <>
            {activeFilter === 'FAN_MADE' && (
              <div
                className="cs-card"
                style={{ margin: '0 calc(16px + var(--safe-right)) 10px calc(16px + var(--safe-left))', fontSize: 12.5, color: 'var(--cs-text-soft)' }}
              >
                {strings.fanMadeBanner}
              </div>
            )}

            <AdvancedFilterBar
              filters={advancedFilters}
              strings={strings}
              onChange={setAdvancedFilters}
              onClear={() => setAdvancedFilters(DEFAULT_ADVANCED_FILTERS)}
            />

            {heroPool.length > 0 && (
              <RotatingHeroBanner
                items={heroPool}
                strings={strings}
                onSelect={openMetaDetail}
                onSurpriseMe={() => {
                  const pick = heroPool[Math.floor(Math.random() * heroPool.length)];
                  if (pick) openMetaDetail(pick);
                }}
              />
            )}

            {activeFilter === 'HOME' && activeProfile && (
              <>
                <ContinueWatchingRow
                  entries={activeProfile.continueWatching}
                  title={strings.continueWatchingTitle}
                  onResume={(cw) =>
                    openMetaDetail({
                      id: cw.mediaId,
                      type: cw.mediaType,
                      name: cw.title,
                      poster: cw.poster,
                      background: cw.background,
                      genres: [],
                      cast: [],
                      director: [],
                      videos: [],
                      trailers: [],
                    })
                  }
                  onRemove={(key) => {
                    const updated = profiles.map((p) =>
                      p.id === activeProfile.id
                        ? { ...p, continueWatching: p.continueWatching.filter((c) => c.key !== key) }
                        : p,
                    );
                    setProfiles(updated);
                    storage.saveProfiles(updated);
                  }}
                />
                <FavoritesRow
                  favorites={activeProfile.favorites}
                  title={strings.favoritesTitle}
                  onSelect={openMetaDetail}
                />
              </>
            )}

            {visibleSections.length === 0 ? (
              <div
                className="cs-card"
                style={{
                  margin: '16px',
                  padding: 28,
                  textAlign: 'center',
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  gap: 10,
                }}
              >
                <h3 className="font-display" style={{ fontSize: 18 }}>{strings.homeNoCatalogsTitle}</h3>
                <p style={{ margin: 0, fontSize: 13, color: 'var(--cs-text-muted)', maxWidth: 420 }}>
                  {strings.homeNoCatalogsSubtitle}
                </p>
                <button type="button" className="cs-btn-primary" onClick={() => setShowAddons(true)}>
                  <RefreshCw size={16} /> Abrir Addons
                </button>
              </div>
            ) : (
              visibleSections.map((sec) => (
                <CatalogCarouselSection
                  key={sec.key}
                  section={sec}
                  strings={strings}
                  onSelectItem={openMetaDetail}
                  onRetry={(key) => {
                    const target = sections.find((s) => s.key === key);
                    if (target) loadSectionData(target, 0);
                  }}
                  onLoadMore={(key) => {
                    const target = sections.find((s) => s.key === key);
                    if (!target || target.isLoadingMore) return;
                    setSections((prev) =>
                      prev.map((s) => (s.key === key ? { ...s, isLoadingMore: true } : s)),
                    );
                    loadSectionData(target, target.nextSkip);
                  }}
                />
              ))
            )}
          </>
        )}

        <footer
          style={{
            padding: '20px 16px 12px',
            textAlign: 'center',
            fontSize: 11.5,
            color: 'var(--cs-text-muted)',
          }}
        >
          CineStream v{APP_VERSION} • iOS &amp; iPadOS (React + Capacitor 6)
        </footer>
      </main>

      {/* iPhone Bottom Navigation Bar */}
      <nav className="cs-bottom-nav" aria-label="Navegação principal">
        {navItems.slice(0, 5).map((item) => (
          <button
            key={item.id}
            type="button"
            className={`cs-bottom-nav-btn ${activeFilter === item.id ? 'active' : ''}`}
            onClick={() => {
              tapHaptic();
              setActiveFilter(item.id);
              setSearchOpen(false);
            }}
          >
            {item.icon}
            <span>{item.label}</span>
          </button>
        ))}
        <button
          type="button"
          className={`cs-bottom-nav-btn ${activeFilter === 'DOWNLOADS' ? 'active' : ''}`}
          onClick={() => {
            tapHaptic();
            setActiveFilter('DOWNLOADS');
            setSearchOpen(false);
          }}
        >
          <Download size={20} />
          <span>Salvos</span>
        </button>
      </nav>

      {/* Modals */}
      {selectedMeta && (
        <MediaDetailModal
          meta={selectedMeta}
          isLoadingMeta={isLoadingMeta}
          isFavorite={isFavSelected}
          strings={strings}
          showingSources={showingSources}
          selectedEpisode={selectedEpisode}
          streams={streams}
          isLoadingStreams={isLoadingStreams}
          streamsQueriedCount={streamsQueriedCount}
          streamsError={streamsError}
          subtitles={subtitles}
          selectedSubtitle={selectedSubtitle}
          downloads={downloads}
          onClose={() => {
            setSelectedMeta(null);
            setShowingSources(false);
          }}
          onToggleFavorite={toggleFavorite}
          onOpenSourcesForMovie={() => fetchSourcesForTarget(selectedMeta, null)}
          onOpenSourcesForEpisode={(ep) => fetchSourcesForTarget(selectedMeta, ep)}
          onBackFromSources={() => setShowingSources(false)}
          onReloadStreams={() => fetchSourcesForTarget(selectedMeta, selectedEpisode)}
          onPlayStream={handlePlayStream}
          onSelectSubtitle={setSelectedSubtitle}
          onDownloadStream={async (stream) => {
            const res = await startOfflineDownload({
              meta: selectedMeta,
              episode: selectedEpisode ?? undefined,
              stream,
              existing: downloads,
              onProgress: setDownloads,
            });
            showToast(res.message);
          }}
          onOpenTrailer={(src) => setTrailerSource(src)}
          onPlayOffline={handlePlayOffline}
        />
      )}

      {playerState && (
        <VideoPlayerModal
          title={playerState.title}
          subtitleLabel={playerState.subtitleLabel}
          playbackUrl={playerState.playbackUrl}
          isHlsHint={playerState.isHls}
          initialPositionMs={playerState.initialPosMs}
          settings={settings}
          availableStreams={streams}
          availableSubtitles={subtitles}
          initialSubtitle={playerState.initialSubtitle}
          hasNextEpisode={Boolean(nextEpisode)}
          apiClient={apiRef.current}
          onSaveProgress={saveProgress}
          onSelectStream={(stream) => handlePlayStream(stream, playerState.initialSubtitle)}
          onNextEpisode={() => {
            if (!nextEpisode || !selectedMeta) return;
            setPlayerState(null);
            fetchSourcesForTarget(selectedMeta, nextEpisode);
          }}
          onClose={() => setPlayerState(null)}
        />
      )}

      {trailerSource && selectedMeta && (
        <TrailerModal
          title={selectedMeta.name}
          youtubeSource={trailerSource}
          onClose={() => setTrailerSource(null)}
        />
      )}

      {showAddons && (
        <AddonManagerModal
          addons={addons}
          onInstallUrl={handleInstallAddon}
          onToggleAddon={(url) => {
            const next = addons.map((a) =>
              a.manifestUrl === url ? { ...a, isEnabled: !a.isEnabled } : a,
            );
            setAddons(next);
            storage.saveAddons(next);
            pushStateIfCloud({ addons: next });
          }}
          onRemoveAddon={(url) => {
            const next = addons.filter((a) => a.manifestUrl !== url);
            setAddons(next);
            storage.saveAddons(next);
            pushStateIfCloud({ addons: next });
          }}
          onTestAddon={(addon): Promise<AddonConnectionTestState> =>
            apiRef.current.testAddonConnection(addon)
          }
          onRestoreCinemeta={async () => {
            const res = await handleInstallAddon(CINEMETA_MANIFEST_URL);
            showToast(res.message);
          }}
          onClose={() => setShowAddons(false)}
        />
      )}

      {showSettings && (
        <SettingsModal
          language={language}
          theme={activeProfile?.themePreferences ?? theme}
          settings={settings}
          useCorsProxy={useCorsProxy}
          corsProxyPrefix={corsProxyPrefix}
          accountEmail={authUser?.email ?? null}
          isGuest={isGuest}
          pairedAccount={pairedAccount}
          isSignedInFirebase={Boolean(authUser)}
          githubUpdateUrl={githubUpdateUrl}
          updateState={updateState}
          onChangeLanguage={(lang) => {
            setLanguage(lang);
            storage.saveLanguage(lang);
          }}
          onChangeTheme={(nextTheme) => {
            setTheme(nextTheme);
            storage.saveTheme(nextTheme);
            if (activeProfile) {
              const nextProfiles = profiles.map((p) =>
                p.id === activeProfile.id ? { ...p, themePreferences: nextTheme } : p,
              );
              setProfiles(nextProfiles);
              storage.saveProfiles(nextProfiles);
            }
          }}
          onChangeSettings={(next) => {
            setSettings(next);
            storage.saveAdvancedSettings(next);
          }}
          onChangeCors={(enabled, prefix) => {
            setUseCorsProxy(enabled);
            setCorsProxyPrefix(prefix);
            apiRef.current.useCorsProxy = enabled;
            apiRef.current.corsProxyPrefix = prefix;
            storage.saveCors(enabled, prefix);
          }}
          onClearCaches={() => apiRef.current.clearCaches()}
          onSyncNow={async () => {
            if (!authUser) return { ok: false, message: 'Faça login com Google para enviar dados para a nuvem.' };
            try {
              await pushStateIfCloud();
              return { ok: true, message: 'Sincronização enviada para o Firestore com sucesso!' };
            } catch (e) {
              return { ok: false, message: e instanceof Error ? e.message : 'Erro ao sincronizar.' };
            }
          }}
          onApprovePairingCode={async (code) => {
            if (!authUser) return { ok: false, message: 'Faça login com Google primeiro.' };
            try {
              await pushStateIfCloud();
              await approvePairingFromPhone(code, authUser);
              return { ok: true, message: `Código ${code} aprovado com sucesso!` };
            } catch (e) {
              return { ok: false, message: e instanceof Error ? e.message : 'Erro ao aprovar código.' };
            }
          }}
          onExportBackup={() =>
            storage.exportBackup({
              addons,
              profiles,
              activeProfileId,
              language,
              corsEnabled: useCorsProxy,
              corsPrefix: corsProxyPrefix,
              advancedSettings: settings,
            })
          }
          onImportBackup={async (json) => {
            try {
              const parsed = storage.parseBackup(json);
              if (parsed.addons) {
                setAddons(parsed.addons);
                await storage.saveAddons(parsed.addons);
              }
              if (parsed.profiles) {
                setProfiles(parsed.profiles);
                await storage.saveProfiles(parsed.profiles);
              }
              if (parsed.activeProfileId) setActiveProfileId(parsed.activeProfileId);
              if (parsed.language) setLanguage(parsed.language);
              if (parsed.advancedSettings) {
                setSettings(parsed.advancedSettings);
                await storage.saveAdvancedSettings(parsed.advancedSettings);
              }
              return { ok: true, message: 'Backup restaurado com sucesso!' };
            } catch (e) {
              return { ok: false, message: e instanceof Error ? e.message : 'JSON inválido.' };
            }
          }}
          onCheckUpdates={(custom) => {
            const url = custom ?? githubUpdateUrl;
            setUpdateState({ kind: 'CHECKING' });
            apiRef.current.checkGitHubUpdate(url, APP_VERSION).then(setUpdateState);
          }}
          onSignInGoogle={handleGoogleSignIn}
          onSignOut={handleSignOut}
          onClose={() => setShowSettings(false)}
        />
      )}

      {toast && (
        <div
          style={{
            position: 'fixed',
            bottom: 'calc(80px + var(--safe-bottom))',
            left: '50%',
            transform: 'translateX(-50%)',
            zIndex: 120,
            padding: '10px 16px',
            borderRadius: 12,
            background: 'rgba(20, 24, 34, 0.96)',
            border: '1px solid var(--cs-primary)',
            color: '#fff',
            fontSize: 13,
            maxWidth: '90vw',
            textAlign: 'center',
            boxShadow: '0 8px 24px rgba(0,0,0,0.45)',
          }}
        >
          {toast}
        </div>
      )}
    </div>
  );
};
export default App;
