import { Preferences } from '@capacitor/preferences';
import {
  AppLanguage,
  DEFAULT_ADVANCED_SETTINGS,
  DEFAULT_GITHUB_VERSION_JSON_URL,
  DEFAULT_THEME_PREFS,
  DownloadedItem,
  InstalledAddon,
  PairedAccount,
  PlayerAdvancedSettings,
  ThemePreferences,
  ViewingProfile,
  createDefaultProfile,
} from '../types/models';
import { createDefaultAddons } from './stremioApi';

const KEYS = {
  addons: 'cs_addons_v1',
  profiles: 'cs_profiles_v1',
  activeProfileId: 'cs_active_profile_id',
  language: 'cs_language',
  theme: 'cs_theme_prefs',
  corsEnabled: 'cs_cors_enabled',
  corsPrefix: 'cs_cors_prefix',
  advancedSettings: 'cs_advanced_settings',
  downloads: 'cs_downloads_v1',
  pairedAccount: 'cs_paired_account',
  githubUrl: 'cs_github_version_url',
  guestMode: 'cs_guest_mode',
} as const;

async function getItem(key: string): Promise<string | null> {
  try {
    const { value } = await Preferences.get({ key });
    if (value != null) return value;
  } catch {
    // Fallback to localStorage on web preview
  }
  try {
    return window.localStorage.getItem(key);
  } catch {
    return null;
  }
}

async function setItem(key: string, value: string): Promise<void> {
  try {
    await Preferences.set({ key, value });
  } catch {
    // Fallback to localStorage
  }
  try {
    window.localStorage.setItem(key, value);
  } catch {
    // Ignore storage quota errors
  }
}

async function removeItem(key: string): Promise<void> {
  try {
    await Preferences.remove({ key });
  } catch {
    // Ignore
  }
  try {
    window.localStorage.removeItem(key);
  } catch {
    // Ignore
  }
}

function safeParse<T>(raw: string | null, fallback: T): T {
  if (!raw) return fallback;
  try {
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export const storage = {
  async loadAddons(): Promise<InstalledAddon[]> {
    const raw = await getItem(KEYS.addons);
    const parsed = safeParse<InstalledAddon[]>(raw, []);
    if (parsed.length > 0) return parsed;
    const defaults = createDefaultAddons();
    await setItem(KEYS.addons, JSON.stringify(defaults));
    return defaults;
  },
  saveAddons: (addons: InstalledAddon[]) => setItem(KEYS.addons, JSON.stringify(addons)),

  async loadProfiles(): Promise<ViewingProfile[]> {
    const raw = await getItem(KEYS.profiles);
    const parsed = safeParse<ViewingProfile[]>(raw, []);
    return parsed.length > 0 ? parsed : [createDefaultProfile()];
  },
  saveProfiles: (profiles: ViewingProfile[]) => setItem(KEYS.profiles, JSON.stringify(profiles)),

  async loadActiveProfileId(): Promise<string> {
    return (await getItem(KEYS.activeProfileId)) || 'profile_main';
  },
  saveActiveProfileId: (id: string) => setItem(KEYS.activeProfileId, id),

  async loadLanguage(): Promise<AppLanguage> {
    const v = await getItem(KEYS.language);
    return v === 'en' || v === 'es' ? v : 'pt-BR';
  },
  saveLanguage: (lang: AppLanguage) => setItem(KEYS.language, lang),

  async loadTheme(): Promise<ThemePreferences> {
    return { ...DEFAULT_THEME_PREFS, ...safeParse<Partial<ThemePreferences>>(await getItem(KEYS.theme), {}) };
  },
  saveTheme: (theme: ThemePreferences) => setItem(KEYS.theme, JSON.stringify(theme)),

  async loadCors(): Promise<{ enabled: boolean; prefix: string }> {
    const enabled = (await getItem(KEYS.corsEnabled)) === 'true';
    const prefix = (await getItem(KEYS.corsPrefix)) ?? '';
    return { enabled, prefix };
  },
  saveCors: async (enabled: boolean, prefix: string) => {
    await setItem(KEYS.corsEnabled, String(enabled));
    await setItem(KEYS.corsPrefix, prefix);
  },

  async loadAdvancedSettings(): Promise<PlayerAdvancedSettings> {
    return {
      ...DEFAULT_ADVANCED_SETTINGS,
      ...safeParse<Partial<PlayerAdvancedSettings>>(await getItem(KEYS.advancedSettings), {}),
    };
  },
  saveAdvancedSettings: (s: PlayerAdvancedSettings) =>
    setItem(KEYS.advancedSettings, JSON.stringify(s)),

  async loadDownloads(): Promise<DownloadedItem[]> {
    return safeParse<DownloadedItem[]>(await getItem(KEYS.downloads), []);
  },
  saveDownloads: (list: DownloadedItem[]) => setItem(KEYS.downloads, JSON.stringify(list)),

  async loadPairedAccount(): Promise<PairedAccount | null> {
    return safeParse<PairedAccount | null>(await getItem(KEYS.pairedAccount), null);
  },
  savePairedAccount: (acc: PairedAccount | null) =>
    acc ? setItem(KEYS.pairedAccount, JSON.stringify(acc)) : removeItem(KEYS.pairedAccount),

  async loadGitHubUrl(): Promise<string> {
    return (await getItem(KEYS.githubUrl)) || DEFAULT_GITHUB_VERSION_JSON_URL;
  },
  saveGitHubUrl: (url: string) => setItem(KEYS.githubUrl, url),

  async loadGuestMode(): Promise<boolean> {
    return (await getItem(KEYS.guestMode)) === 'true';
  },
  saveGuestMode: (isGuest: boolean) =>
    isGuest ? setItem(KEYS.guestMode, 'true') : removeItem(KEYS.guestMode),

  async exportBackup(payload: {
    addons: InstalledAddon[];
    profiles: ViewingProfile[];
    activeProfileId: string;
    language: AppLanguage;
    corsEnabled: boolean;
    corsPrefix: string;
    advancedSettings: PlayerAdvancedSettings;
  }): Promise<string> {
    return JSON.stringify({ app: 'CineStream', version: '1.3.0', exportedAt: new Date().toISOString(), ...payload }, null, 2);
  },

  parseBackup(rawJson: string): Partial<{
    addons: InstalledAddon[];
    profiles: ViewingProfile[];
    activeProfileId: string;
    language: AppLanguage;
    corsEnabled: boolean;
    corsPrefix: string;
    advancedSettings: PlayerAdvancedSettings;
  }> {
    const parsed = JSON.parse(rawJson) as Record<string, unknown>;
    if (!parsed || typeof parsed !== 'object') throw new Error('JSON de backup inválido.');
    return {
      addons: Array.isArray(parsed.addons) ? (parsed.addons as InstalledAddon[]) : undefined,
      profiles: Array.isArray(parsed.profiles) ? (parsed.profiles as ViewingProfile[]) : undefined,
      activeProfileId: typeof parsed.activeProfileId === 'string' ? parsed.activeProfileId : undefined,
      language:
        parsed.language === 'pt-BR' || parsed.language === 'en' || parsed.language === 'es'
          ? parsed.language
          : undefined,
      corsEnabled: typeof parsed.corsEnabled === 'boolean' ? parsed.corsEnabled : undefined,
      corsPrefix: typeof parsed.corsPrefix === 'string' ? parsed.corsPrefix : undefined,
      advancedSettings:
        parsed.advancedSettings && typeof parsed.advancedSettings === 'object'
          ? { ...DEFAULT_ADVANCED_SETTINGS, ...(parsed.advancedSettings as Partial<PlayerAdvancedSettings>) }
          : undefined,
    };
  },
};
