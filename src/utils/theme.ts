import { ThemePreferences } from '../types/models';

function hexToRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '').trim();
  if (!/^[0-9a-fA-F]{6}$/.test(clean)) return [9, 9, 13];
  return [
    parseInt(clean.slice(0, 2), 16),
    parseInt(clean.slice(2, 4), 16),
    parseInt(clean.slice(4, 6), 16),
  ];
}

function rgbToHex(r: number, g: number, b: number): string {
  const clamp = (n: number) => Math.max(0, Math.min(255, Math.round(n)));
  return `#${[clamp(r), clamp(g), clamp(b)].map((v) => v.toString(16).padStart(2, '0')).join('')}`;
}

function lerpColor(a: string, b: string, t: number): string {
  const [ar, ag, ab] = hexToRgb(a);
  const [br, bg, bb] = hexToRgb(b);
  return rgbToHex(ar + (br - ar) * t, ag + (bg - ag) * t, ab + (bb - ab) * t);
}

function luminance(hex: string): number {
  const [r, g, b] = hexToRgb(hex).map((v) => v / 255);
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

export function applyThemeCssVars(prefs: ThemePreferences): void {
  const root = document.documentElement;
  const accent = prefs.accentColor;
  const bg = prefs.backgroundColor;
  const onAccent = luminance(accent) > 0.55 ? '#0A0A0E' : '#FFFFFF';

  root.style.setProperty('--cs-primary', accent);
  root.style.setProperty('--cs-on-primary', onAccent);
  root.style.setProperty('--cs-primary-soft', `${accent}33`);
  root.style.setProperty('--cs-bg', bg);

  if (prefs.isDarkMode) {
    root.style.setProperty('--cs-surface', lerpColor(bg, '#1A2030', 0.36));
    root.style.setProperty('--cs-surface-variant', lerpColor(bg, '#232A3D', 0.45));
    root.style.setProperty('--cs-card', lerpColor(bg, '#2B344B', 0.48));
    root.style.setProperty('--cs-outline', lerpColor(bg, '#64748B', 0.48));
    root.style.setProperty('--cs-border', lerpColor(bg, '#475569', 0.38));
    root.style.setProperty('--cs-text', '#FFFFFF');
    root.style.setProperty('--cs-text-soft', '#E2E8F0');
    root.style.setProperty('--cs-text-muted', '#94A3B8');
  } else {
    root.style.setProperty('--cs-surface', lerpColor(bg, '#FFFFFF', 0.65));
    root.style.setProperty('--cs-surface-variant', lerpColor(bg, '#E2E8F0', 0.55));
    root.style.setProperty('--cs-card', '#FFFFFF');
    root.style.setProperty('--cs-outline', '#94A3B8');
    root.style.setProperty('--cs-border', '#CBD5E1');
    root.style.setProperty('--cs-text', '#0F172A');
    root.style.setProperty('--cs-text-soft', '#1E293B');
    root.style.setProperty('--cs-text-muted', '#475569');
  }

  root.style.setProperty('--cs-gold', '#F5C518');
  root.style.setProperty('--cs-sky', '#38BDF8');
  root.style.setProperty('--cs-emerald', '#10B981');
  root.style.setProperty('--cs-amber', '#F59E0B');
  root.style.setProperty('--cs-error', '#EF4444');
}
