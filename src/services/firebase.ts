import { initializeApp, getApps, FirebaseApp } from 'firebase/app';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut as firebaseSignOut,
  onAuthStateChanged,
  User,
  Auth,
} from 'firebase/auth';
import {
  getFirestore,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  onSnapshot,
  serverTimestamp,
  Timestamp,
  Firestore,
} from 'firebase/firestore';
import {
  AppLanguage,
  InstalledAddon,
  MAX_CONTINUE_WATCHING,
  MAX_FAVORITES,
  MAX_PROFILES,
  PairedAccount,
  PlayerAdvancedSettings,
  ThemePreferences,
  ViewingProfile,
} from '../types/models';

/**
 * Public Firebase client configuration matching the existing Android project
 * (gen-lang-client-0707008875) and firestore.rules database ID.
 * Can be overridden at build time via VITE_FIREBASE_* env variables.
 */
const FIREBASE_CONFIG = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || 'AIzaSyDOPDWkaVQ-QVGKvRFZlqfH4MoxI6i4WIk',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || 'gen-lang-client-0707008875.firebaseapp.com',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || 'gen-lang-client-0707008875',
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || 'gen-lang-client-0707008875.firebasestorage.app',
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '667613880158',
  appId: import.meta.env.VITE_FIREBASE_APP_ID || '1:667613880158:web:cinestream-ios-port',
};

const FIRESTORE_DATABASE_ID =
  import.meta.env.VITE_FIRESTORE_DATABASE_ID ||
  'ai-studio-android-cinestre-896e75b3-509b-4ee4-a952-620ff1d00874';

let appInstance: FirebaseApp | null = null;
let authInstance: Auth | null = null;
let dbInstance: Firestore | null = null;

export const CLIENT_ORIGIN_ID = `ios_${Math.random().toString(36).slice(2, 12)}`;

function ensureFirebase(): { app: FirebaseApp; auth: Auth; db: Firestore } {
  if (!appInstance) {
    appInstance = getApps().length > 0 ? getApps()[0] : initializeApp(FIREBASE_CONFIG);
  }
  if (!authInstance) authInstance = getAuth(appInstance);
  if (!dbInstance) dbInstance = getFirestore(appInstance, FIRESTORE_DATABASE_ID);
  return { app: appInstance, auth: authInstance, db: dbInstance };
}

export function observeAuthUser(cb: (user: User | null) => void): () => void {
  try {
    const { auth } = ensureFirebase();
    return onAuthStateChanged(auth, cb);
  } catch {
    cb(null);
    return () => {};
  }
}

export async function signInWithGoogleWeb(): Promise<User> {
  const { auth } = ensureFirebase();
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  const cred = await signInWithPopup(auth, provider);
  return cred.user;
}

export async function signOutAccount(): Promise<void> {
  const { auth } = ensureFirebase();
  await firebaseSignOut(auth);
}

export interface CloudAppPayload {
  languageCode: AppLanguage;
  useCorsProxy: boolean;
  corsProxyPrefix: string;
  activeProfileId: string;
  addons: InstalledAddon[];
  profiles: ViewingProfile[];
  themeColors?: ThemePreferences;
  settings?: PlayerAdvancedSettings;
  syncId?: string;
  clientUpdatedAtMs?: number;
  clientOriginId?: string;
}

function hexToArgbInt(hex: string, fallback = 0xffe50914): number {
  const clean = hex.replace('#', '').trim();
  if (!/^[0-9a-fA-F]{6}$/.test(clean)) return fallback;
  return (0xff000000 | parseInt(clean, 16)) >>> 0;
}

function argbToHex(argb: unknown, fallback = '#E50914'): string {
  if (typeof argb !== 'number' || !Number.isFinite(argb)) return fallback;
  const rgb = (argb & 0xffffff).toString(16).padStart(6, '0').toUpperCase();
  return `#${rgb}`;
}

export function generatePairingCode(): string {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const rand = (n: number) =>
    Array.from({ length: n }, () => chars[Math.floor(Math.random() * chars.length)]).join('');
  return `${rand(3)}-${rand(3)}`;
}

export function normalizePairingCode(raw: string): string | null {
  const clean = raw.toUpperCase().replace(/[^A-Z0-9]/g, '');
  if (clean.length !== 6) return null;
  return `${clean.slice(0, 3)}-${clean.slice(3, 6)}`;
}

export async function createTvPairingSession(code: string): Promise<void> {
  const { db } = ensureFirebase();
  const normalized = normalizePairingCode(code);
  if (!normalized) throw new Error('Código de pareamento inválido.');
  await setDoc(doc(db, 'tv_pairing', normalized), {
    status: 'pending',
    createdAt: serverTimestamp(),
    expiresAt: Timestamp.fromMillis(Date.now() + 14 * 60 * 1000),
  });
}

export function observePairingSession(
  code: string,
  callbacks: {
    onApproved: (account: PairedAccount) => void;
    onExpired: () => void;
    onError: (msg: string) => void;
  },
): () => void {
  const normalized = normalizePairingCode(code);
  if (!normalized) {
    callbacks.onError('Código inválido.');
    return () => {};
  }
  const { db } = ensureFirebase();
  return onSnapshot(
    doc(db, 'tv_pairing', normalized),
    (snap) => {
      if (!snap.exists()) return;
      const data = snap.data();
      if (data.status === 'approved' && typeof data.uid === 'string') {
        callbacks.onApproved({
          uid: data.uid,
          email: typeof data.email === 'string' ? data.email : undefined,
          displayName: typeof data.displayName === 'string' ? data.displayName : undefined,
          photoUrl: typeof data.photoURL === 'string' ? data.photoURL : undefined,
          syncToken: typeof data.syncToken === 'string' ? data.syncToken : undefined,
          syncId: typeof data.syncId === 'string' ? data.syncId : undefined,
        });
      }
    },
    (err) => callbacks.onError(err.message),
  );
}

export async function deletePairingSession(code: string): Promise<void> {
  const normalized = normalizePairingCode(code);
  if (!normalized) return;
  const { db } = ensureFirebase();
  await deleteDoc(doc(db, 'tv_pairing', normalized)).catch(() => {});
}

export async function approvePairingFromPhone(code: string, user: User): Promise<void> {
  const { db } = ensureFirebase();
  const normalized = normalizePairingCode(code);
  if (!normalized) throw new Error('Código inválido (use o formato XXX-XXX).');
  const ref = doc(db, 'tv_pairing', normalized);
  const snap = await getDoc(ref);
  if (!snap.exists()) throw new Error(`Código ${normalized} não encontrado ou já usado.`);
  if (snap.data().status !== 'pending') throw new Error('Este código já foi utilizado.');
  await updateDoc(ref, {
    status: 'approved',
    uid: user.uid,
    email: (user.email ?? '').slice(0, 254),
    displayName: (user.displayName ?? '').slice(0, 120),
    photoURL: (user.photoURL ?? '').slice(0, 500),
    approvedAt: serverTimestamp(),
  });
}

export async function pushCloudAppData(uid: string, payload: CloudAppPayload): Promise<void> {
  const { db } = ensureFirebase();
  const ref = doc(db, 'users', uid, 'appData', 'state');
  const existing = await getDoc(ref);
  const activeProfile =
    payload.profiles.find((p) => p.id === payload.activeProfileId) ?? payload.profiles[0];

  const data: Record<string, unknown> = {
    userId: uid,
    languageCode: payload.languageCode,
    useCorsProxy: payload.useCorsProxy,
    corsProxyPrefix: payload.corsProxyPrefix.slice(0, 300),
    activeProfileId: payload.activeProfileId.slice(0, 64),
    addons: payload.addons.slice(0, 40),
    profiles: payload.profiles.slice(0, MAX_PROFILES),
    favorites: (activeProfile?.favorites ?? []).slice(0, MAX_FAVORITES),
    continueWatching: (activeProfile?.continueWatching ?? []).slice(0, MAX_CONTINUE_WATCHING),
    themeColors: activeProfile
      ? {
          darkMode: activeProfile.themePreferences.isDarkMode,
          accentColorArgb: hexToArgbInt(activeProfile.themePreferences.accentColor),
          backgroundColorArgb: hexToArgbInt(activeProfile.themePreferences.backgroundColor, 0xff09090d),
        }
      : undefined,
    settings: payload.settings,
    clientUpdatedAtMs: Date.now(),
    clientOriginId: CLIENT_ORIGIN_ID,
    updatedAt: serverTimestamp(),
  };

  if (!existing.exists()) {
    data.createdAt = serverTimestamp();
    await setDoc(ref, data);
  } else {
    delete data.userId;
    await updateDoc(ref, data);
  }
}

function decodeCloudPayload(raw: Record<string, unknown>): Partial<CloudAppPayload> {
  const themeMap = raw.themeColors as Record<string, unknown> | undefined;
  return {
    languageCode:
      raw.languageCode === 'en' || raw.languageCode === 'es' ? raw.languageCode : 'pt-BR',
    useCorsProxy: Boolean(raw.useCorsProxy),
    corsProxyPrefix: typeof raw.corsProxyPrefix === 'string' ? raw.corsProxyPrefix : '',
    activeProfileId: typeof raw.activeProfileId === 'string' ? raw.activeProfileId : 'profile_main',
    addons: Array.isArray(raw.addons) ? (raw.addons as InstalledAddon[]) : undefined,
    profiles: Array.isArray(raw.profiles) ? (raw.profiles as ViewingProfile[]) : undefined,
    themeColors: themeMap
      ? {
          isDarkMode: themeMap.darkMode !== false,
          accentColor: argbToHex(themeMap.accentColorArgb, '#E50914'),
          backgroundColor: argbToHex(themeMap.backgroundColorArgb, '#09090D'),
        }
      : undefined,
    settings: raw.settings as PlayerAdvancedSettings | undefined,
    clientUpdatedAtMs: typeof raw.clientUpdatedAtMs === 'number' ? raw.clientUpdatedAtMs : 0,
    clientOriginId: typeof raw.clientOriginId === 'string' ? raw.clientOriginId : undefined,
  };
}

export async function pullCloudAppData(uid: string): Promise<Partial<CloudAppPayload> | null> {
  const { db } = ensureFirebase();
  const snap = await getDoc(doc(db, 'users', uid, 'appData', 'state'));
  if (!snap.exists()) return null;
  return decodeCloudPayload(snap.data());
}

export function observeCloudAppData(
  uid: string,
  onChange: (data: Partial<CloudAppPayload>) => void,
): () => void {
  const { db } = ensureFirebase();
  return onSnapshot(doc(db, 'users', uid, 'appData', 'state'), (snap) => {
    if (!snap.exists()) return;
    const decoded = decodeCloudPayload(snap.data());
    if (decoded.clientOriginId === CLIENT_ORIGIN_ID) return;
    onChange(decoded);
  });
}

export function observeSyncVault(
  syncId: string,
  onChange: (data: Partial<CloudAppPayload>) => void,
): () => void {
  if (!syncId || syncId.length < 32) return () => {};
  const { db } = ensureFirebase();
  return onSnapshot(doc(db, 'sync_vault', syncId), (snap) => {
    if (!snap.exists()) return;
    const decoded = decodeCloudPayload(snap.data());
    if (decoded.clientOriginId === CLIENT_ORIGIN_ID) return;
    onChange(decoded);
  });
}
