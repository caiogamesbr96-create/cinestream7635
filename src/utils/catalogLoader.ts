import {
  AppLanguage,
  CINEMETA_MANIFEST_URL,
  CatalogSection,
  HomeFilter,
  InstalledAddon,
  MetaItem,
  isFeaturedBrAddon,
} from '../types/models';
import { StremioApiClient } from '../services/stremioApi';

export function buildSectionsForFilter(
  addons: InstalledAddon[],
  filter: HomeFilter,
  language: AppLanguage,
): CatalogSection[] {
  const enabled = addons
    .filter((a) => a.isEnabled && a.manifest.catalogs.length > 0)
    .sort((a, b) => Number(isFeaturedBrAddon(b)) - Number(isFeaturedBrAddon(a)));

  const sections: CatalogSection[] = [];
  const seenKeys = new Set<string>();

  const pushSection = (sec: CatalogSection) => {
    if (seenKeys.has(sec.key)) return;
    seenKeys.add(sec.key);
    sections.push(sec);
  };

  for (const addon of enabled) {
    const isCinemeta = addon.manifestUrl.includes('v3-cinemeta');
    for (const catalog of addon.manifest.catalogs) {
      const hasRequiredSearch = catalog.extra.some(
        (e) => e.name.toLowerCase() === 'search' && e.isRequired,
      );
      if (hasRequiredSearch) continue;

      const t = catalog.type.toLowerCase();
      const hay = `${catalog.name} ${catalog.id}`.toLowerCase();
      const isAnimeCat = t === 'anime' || hay.includes('anime') || hay.includes('dorama') || hay.includes('anima');

      if (filter === 'MOVIES' && t !== 'movie') continue;
      if (filter === 'SERIES' && t !== 'series') continue;
      if (filter === 'ANIMES' && !isAnimeCat) continue;
      if (filter === 'FAN_MADE' && isCinemeta) continue;

      pushSection({
        key: `${addon.manifestUrl}|${catalog.type}|${catalog.id}`,
        addonName: addon.manifest.name,
        addonBaseUrl: addon.baseUrl,
        catalog,
        displayTitle: StremioApiClient.formatCatalogTitle(catalog.name, catalog.type, language),
        items: [],
        isLoading: true,
        isLoadingMore: false,
        nextSkip: 0,
        hasMore: catalog.extra.some((e) => e.name.toLowerCase() === 'skip') || isCinemeta,
      });
    }
  }

  // Dedicated rich Anime feeds from Cinemeta so Animes tab is always populated
  if (filter === 'ANIMES') {
    const cinemeta = addons.find((a) => a.isEnabled && a.manifestUrl.includes('v3-cinemeta'));
    const base = cinemeta?.baseUrl ?? 'https://v3-cinemeta.strem.io';
    const name = cinemeta?.manifest.name ?? 'Cinemeta';
    pushSection({
      key: `${CINEMETA_MANIFEST_URL}|series|top|genre=Animation`,
      addonName: name,
      addonBaseUrl: base,
      catalog: { type: 'series', id: 'top', name: 'Animações & Animes', extra: [{ name: 'genre' }, { name: 'skip' }] },
      displayTitle: 'Animes & Animações - Séries',
      items: [],
      isLoading: true,
      isLoadingMore: false,
      nextSkip: 0,
      hasMore: true,
      genreParam: 'Animation',
    });
    pushSection({
      key: `${CINEMETA_MANIFEST_URL}|movie|top|genre=Animation`,
      addonName: name,
      addonBaseUrl: base,
      catalog: { type: 'movie', id: 'top', name: 'Filmes de Animação', extra: [{ name: 'genre' }, { name: 'skip' }] },
      displayTitle: 'Filmes de Animação & Anime',
      items: [],
      isLoading: true,
      isLoadingMore: false,
      nextSkip: 0,
      hasMore: true,
      genreParam: 'Animation',
    });
  }

  return sections.slice(0, 14);
}

export async function searchAllAddons(
  api: StremioApiClient,
  addons: InstalledAddon[],
  query: string,
): Promise<MetaItem[]> {
  const clean = query.trim();
  if (!clean) return [];

  const targets: { addon: InstalledAddon; type: string; catalogId: string }[] = [];
  for (const addon of addons) {
    if (!addon.isEnabled) continue;
    for (const cat of addon.manifest.catalogs) {
      if (cat.extra.some((e) => e.name.toLowerCase() === 'search')) {
        targets.push({ addon, type: cat.type, catalogId: cat.id });
      }
    }
  }

  if (!targets.some((t) => t.addon.manifestUrl.includes('v3-cinemeta'))) {
    const fallbackCine: InstalledAddon = {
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
        resources: [],
        catalogs: [],
        idPrefixes: ['tt'],
      },
    };
    targets.push({ addon: fallbackCine, type: 'movie', catalogId: 'top' });
    targets.push({ addon: fallbackCine, type: 'series', catalogId: 'top' });
  }

  const settled = await Promise.allSettled(
    targets.slice(0, 10).map((t) =>
      api.fetchCatalog({
        baseUrl: t.addon.baseUrl,
        type: t.type,
        catalogId: t.catalogId,
        searchQuery: clean,
        sourceAddonName: t.addon.manifest.name,
        bypassCache: true,
      }),
    ),
  );

  const seen = new Set<string>();
  const out: MetaItem[] = [];
  for (const r of settled) {
    if (r.status !== 'fulfilled') continue;
    for (const item of r.value) {
      const k = `${item.type}:${item.id}`;
      if (!seen.has(k)) {
        seen.add(k);
        out.push(item);
      }
    }
  }
  return out;
}
