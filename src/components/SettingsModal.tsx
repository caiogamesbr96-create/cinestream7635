import React, { useState } from 'react';
import {
  X,
  Palette,
  Play,
  Subtitles,
  Wifi,
  Shield,
  Cloud,
  Download,
  Upload,
  RefreshCw,
  ExternalLink,
  Smartphone,
  LogOut,
  CheckCircle2,
  AlertCircle,
} from 'lucide-react';
import {
  APP_VERSION,
  AppLanguage,
  DEFAULT_CORS_PROXY_PREFIX,
  DEFAULT_GITHUB_RELEASES_LATEST_URL,
  GitHubUpdateState,
  InterfaceLayoutPref,
  PairedAccount,
  PlayerAdvancedSettings,
  SubtitleBgPref,
  SubtitleColorPref,
  SubtitleSizePref,
  THEME_PRESETS,
  ThemePreferences,
  VideoQualityPref,
} from '../types/models';

type SettingsTab = 'VISUAL' | 'PLAYBACK' | 'SUBS' | 'NETWORK' | 'PARENTAL' | 'ACCOUNT';

interface SettingsModalProps {
  language: AppLanguage;
  theme: ThemePreferences;
  settings: PlayerAdvancedSettings;
  useCorsProxy: boolean;
  corsProxyPrefix: string;
  accountEmail: string | null;
  isGuest: boolean;
  pairedAccount: PairedAccount | null;
  isSignedInFirebase: boolean;
  githubUpdateUrl: string;
  updateState: GitHubUpdateState;
  onChangeLanguage: (lang: AppLanguage) => void;
  onChangeTheme: (theme: ThemePreferences) => void;
  onChangeSettings: (settings: PlayerAdvancedSettings) => void;
  onChangeCors: (enabled: boolean, prefix: string) => void;
  onClearCaches: () => void;
  onSyncNow: () => Promise<{ ok: boolean; message: string }>;
  onApprovePairingCode: (code: string) => Promise<{ ok: boolean; message: string }>;
  onExportBackup: () => Promise<string>;
  onImportBackup: (json: string) => Promise<{ ok: boolean; message: string }>;
  onCheckUpdates: (customUrl?: string) => void;
  onSignInGoogle: () => void;
  onSignOut: () => void;
  onClose: () => void;
}

export const SettingsModal: React.FC<SettingsModalProps> = ({
  language,
  theme,
  settings,
  useCorsProxy,
  corsProxyPrefix,
  accountEmail,
  isGuest,
  pairedAccount,
  isSignedInFirebase,
  githubUpdateUrl,
  updateState,
  onChangeLanguage,
  onChangeTheme,
  onChangeSettings,
  onChangeCors,
  onClearCaches,
  onSyncNow,
  onApprovePairingCode,
  onExportBackup,
  onImportBackup,
  onCheckUpdates,
  onSignInGoogle,
  onSignOut,
  onClose,
}) => {
  const [tab, setTab] = useState<SettingsTab>('VISUAL');
  const [pairCodeInput, setPairCodeInput] = useState('');
  const [statusMsg, setStatusMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const [pinDraft, setPinDraft] = useState(settings.parentalPin ?? '');
  const [backupText, setBackupText] = useState('');

  const handleSync = async () => {
    const r = await onSyncNow();
    setStatusMsg({ ok: r.ok, text: r.message });
  };

  const handleApproveCode = async () => {
    if (!pairCodeInput.trim()) return;
    const r = await onApprovePairingCode(pairCodeInput);
    setStatusMsg({ ok: r.ok, text: r.message });
    if (r.ok) setPairCodeInput('');
  };

  const handleExport = async () => {
    const json = await onExportBackup();
    setBackupText(json);
    try {
      const blob = new Blob([json], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `cinestream-backup-v${APP_VERSION}.json`;
      a.click();
      URL.revokeObjectURL(url);
      setStatusMsg({ ok: true, text: 'Backup JSON exportado com sucesso.' });
    } catch {
      setStatusMsg({ ok: true, text: 'Backup JSON gerado na caixa abaixo.' });
    }
  };

  const handleImport = async () => {
    if (!backupText.trim()) return;
    const r = await onImportBackup(backupText);
    setStatusMsg({ ok: r.ok, text: r.message });
  };

  const tabs: { id: SettingsTab; label: string; icon: React.ReactNode }[] = [
    { id: 'VISUAL', label: 'Visual', icon: <Palette size={14} /> },
    { id: 'PLAYBACK', label: 'Player', icon: <Play size={14} /> },
    { id: 'SUBS', label: 'Legendas', icon: <Subtitles size={14} /> },
    { id: 'NETWORK', label: 'Rede', icon: <Wifi size={14} /> },
    { id: 'PARENTAL', label: 'Parental', icon: <Shield size={14} /> },
    { id: 'ACCOUNT', label: 'Conta', icon: <Cloud size={14} /> },
  ];

  return (
    <div className="cs-modal-backdrop" role="dialog" aria-modal="true" onClick={onClose}>
      <div className="cs-modal-sheet" style={{ maxWidth: 800 }} onClick={(e) => e.stopPropagation()}>
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '14px 16px',
            borderBottom: '1px solid var(--cs-border)',
          }}
        >
          <div>
            <h2 className="font-display" style={{ fontSize: 20, fontWeight: 800 }}>
              Configurações
            </h2>
            <div style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>
              CineStream iOS / iPadOS • v{APP_VERSION}
            </div>
          </div>
          <button type="button" className="cs-icon-btn" onClick={onClose} aria-label="Fechar configurações">
            <X size={20} />
          </button>
        </div>

        <div style={{ padding: '8px 16px', borderBottom: '1px solid var(--cs-border)' }}>
          <div className="cs-pill-row" style={{ padding: 0 }}>
            {tabs.map((t) => (
              <button
                key={t.id}
                type="button"
                className={`cs-pill ${tab === t.id ? 'active' : ''}`}
                onClick={() => setTab(t.id)}
              >
                {t.icon}
                <span>{t.label}</span>
              </button>
            ))}
          </div>
        </div>

        <div style={{ flex: 1, overflowY: 'auto', padding: 16, display: 'flex', flexDirection: 'column', gap: 14 }}>
          {statusMsg && (
            <div
              style={{
                padding: '10px 12px',
                borderRadius: 10,
                fontSize: 12.5,
                display: 'flex',
                alignItems: 'center',
                gap: 8,
                background: statusMsg.ok ? 'rgba(16,185,129,0.14)' : 'rgba(239,68,68,0.14)',
                border: `1px solid ${statusMsg.ok ? 'var(--cs-emerald)' : 'var(--cs-error)'}`,
                color: statusMsg.ok ? 'var(--cs-emerald)' : '#fca5a5',
              }}
            >
              {statusMsg.ok ? <CheckCircle2 size={15} /> : <AlertCircle size={15} />}
              <span>{statusMsg.text}</span>
            </div>
          )}

          {tab === 'VISUAL' && (
            <>
              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ fontWeight: 700, fontSize: 14 }}>Idioma da Interface</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {([
                    ['pt-BR', 'Português (BR)'],
                    ['en', 'English'],
                    ['es', 'Español'],
                  ] as [AppLanguage, string][]).map(([code, label]) => (
                    <button
                      key={code}
                      type="button"
                      className={`cs-pill ${language === code ? 'active' : ''}`}
                      onClick={() => onChangeLanguage(code)}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ fontWeight: 700, fontSize: 14 }}>Layout Adaptativo</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {([
                    ['AUTO', 'Automático'],
                    ['IPHONE', 'iPhone (Barra Inferior)'],
                    ['IPAD', 'iPad (Barra Lateral)'],
                  ] as [InterfaceLayoutPref, string][]).map(([val, label]) => (
                    <button
                      key={val}
                      type="button"
                      className={`cs-pill ${settings.interfaceLayout === val ? 'active' : ''}`}
                      onClick={() => onChangeSettings({ ...settings, interfaceLayout: val })}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  <span style={{ fontWeight: 700, fontSize: 14 }}>Modo Escuro / Claro</span>
                  <button
                    type="button"
                    className={`cs-pill ${theme.isDarkMode ? 'active' : ''}`}
                    onClick={() => {
                      const nextDark = !theme.isDarkMode;
                      onChangeTheme({
                        ...theme,
                        isDarkMode: nextDark,
                        backgroundColor: nextDark ? '#09090D' : '#F4F5F8',
                      });
                    }}
                  >
                    {theme.isDarkMode ? 'Escuro' : 'Claro'}
                  </button>
                </div>

                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>Paletas prontas</div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {THEME_PRESETS.map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      className="cs-pill"
                      style={{
                        borderColor:
                          theme.accentColor.toLowerCase() === p.accent.toLowerCase()
                            ? p.accent
                            : 'var(--cs-border)',
                      }}
                      onClick={() =>
                        onChangeTheme({
                          ...theme,
                          accentColor: p.accent,
                          backgroundColor: theme.isDarkMode ? p.darkBg : p.lightBg,
                        })
                      }
                    >
                      <span style={{ width: 12, height: 12, borderRadius: 999, background: p.accent }} />
                      {p.name}
                    </button>
                  ))}
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                  <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontSize: 12.5 }}>
                    <span style={{ color: 'var(--cs-text-muted)' }}>Cor de Destaque</span>
                    <input
                      type="color"
                      value={theme.accentColor}
                      onChange={(e) => onChangeTheme({ ...theme, accentColor: e.target.value })}
                      style={{ width: '100%', height: 44, border: 0, borderRadius: 10, background: 'none' }}
                    />
                  </label>
                  <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontSize: 12.5 }}>
                    <span style={{ color: 'var(--cs-text-muted)' }}>Cor de Fundo</span>
                    <input
                      type="color"
                      value={theme.backgroundColor}
                      onChange={(e) => onChangeTheme({ ...theme, backgroundColor: e.target.value })}
                      style={{ width: '100%', height: 44, border: 0, borderRadius: 10, background: 'none' }}
                    />
                  </label>
                </div>
              </div>
            </>
          )}

          {tab === 'PLAYBACK' && (
            <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <ToggleRow
                label="Avançar para próximo episódio automaticamente"
                checked={settings.autoPlayNextEpisode}
                onToggle={() =>
                  onChangeSettings({ ...settings, autoPlayNextEpisode: !settings.autoPlayNextEpisode })
                }
              />
              <ToggleRow
                label="Mostrar botão Pular Abertura (+85s)"
                checked={settings.showSkipIntroButton}
                onToggle={() =>
                  onChangeSettings({ ...settings, showSkipIntroButton: !settings.showSkipIntroButton })
                }
              />
              <ToggleRow
                label="Modo economia de dados"
                checked={settings.dataSaverMode}
                onToggle={() => onChangeSettings({ ...settings, dataSaverMode: !settings.dataSaverMode })}
              />
              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Qualidade preferida</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {(['AUTO', 'P1080', 'P720', 'P480'] as VideoQualityPref[]).map((q) => (
                    <button
                      key={q}
                      type="button"
                      className={`cs-pill ${settings.preferredQuality === q ? 'active' : ''}`}
                      onClick={() => onChangeSettings({ ...settings, preferredQuality: q })}
                    >
                      {q === 'AUTO' ? 'Automática' : `${q.slice(1)}p`}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          )}

          {tab === 'SUBS' && (
            <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Tamanho da legenda</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {(['SMALL', 'MEDIUM', 'LARGE', 'EXTRA_LARGE'] as SubtitleSizePref[]).map((s) => (
                    <button
                      key={s}
                      type="button"
                      className={`cs-pill ${settings.subtitleSize === s ? 'active' : ''}`}
                      onClick={() => onChangeSettings({ ...settings, subtitleSize: s })}
                    >
                      {s === 'SMALL' ? 'Pequena' : s === 'MEDIUM' ? 'Média' : s === 'LARGE' ? 'Grande' : 'Extra Grande'}
                    </button>
                  ))}
                </div>
              </div>
              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Cor</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {(['WHITE', 'YELLOW', 'CYAN'] as SubtitleColorPref[]).map((c) => (
                    <button
                      key={c}
                      type="button"
                      className={`cs-pill ${settings.subtitleColor === c ? 'active' : ''}`}
                      onClick={() => onChangeSettings({ ...settings, subtitleColor: c })}
                    >
                      {c === 'WHITE' ? 'Branco' : c === 'YELLOW' ? 'Amarelo' : 'Ciano'}
                    </button>
                  ))}
                </div>
              </div>
              <div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Fundo da legenda</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {(['TRANSPARENT', 'SHADOW', 'BLACK_BOX'] as SubtitleBgPref[]).map((bg) => (
                    <button
                      key={bg}
                      type="button"
                      className={`cs-pill ${settings.subtitleBackground === bg ? 'active' : ''}`}
                      onClick={() => onChangeSettings({ ...settings, subtitleBackground: bg })}
                    >
                      {bg === 'TRANSPARENT' ? 'Transparente' : bg === 'SHADOW' ? 'Sombra' : 'Caixa Preta'}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          )}

          {tab === 'NETWORK' && (
            <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <ToggleRow
                label="Usar proxy CORS (útil para alguns addons na web/Safari)"
                checked={useCorsProxy}
                onToggle={() =>
                  onChangeCors(!useCorsProxy, corsProxyPrefix || DEFAULT_CORS_PROXY_PREFIX)
                }
              />
              <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontSize: 12.5 }}>
                <span style={{ color: 'var(--cs-text-muted)' }}>Prefixo do Proxy CORS</span>
                <input
                  className="cs-input"
                  value={corsProxyPrefix}
                  placeholder={DEFAULT_CORS_PROXY_PREFIX}
                  onChange={(e) => onChangeCors(useCorsProxy, e.target.value)}
                />
              </label>
              <button
                type="button"
                className="cs-btn-outline"
                onClick={() => {
                  onClearCaches();
                  setStatusMsg({ ok: true, text: 'Cache de catálogos e metadados limpo!' });
                }}
              >
                <RefreshCw size={15} /> Limpar cache em memória
              </button>
            </div>
          )}

          {tab === 'PARENTAL' && (
            <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <ToggleRow
                label="Ocultar conteúdos adultos (+18)"
                checked={settings.lockAdultContent}
                onToggle={() =>
                  onChangeSettings({ ...settings, lockAdultContent: !settings.lockAdultContent })
                }
              />
              <ToggleRow
                label="Proteger Gerenciador de Addons com PIN"
                checked={settings.lockAddonManager}
                onToggle={() =>
                  onChangeSettings({ ...settings, lockAddonManager: !settings.lockAddonManager })
                }
              />
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <input
                  className="cs-input"
                  type="password"
                  inputMode="numeric"
                  maxLength={4}
                  placeholder="PIN de 4 dígitos"
                  value={pinDraft}
                  onChange={(e) => setPinDraft(e.target.value.replace(/\D/g, '').slice(0, 4))}
                />
                <button
                  type="button"
                  className="cs-btn-primary"
                  onClick={() => {
                    onChangeSettings({
                      ...settings,
                      parentalPin: pinDraft.length === 4 ? pinDraft : null,
                    });
                    setStatusMsg({
                      ok: true,
                      text: pinDraft.length === 4 ? 'PIN parental salvo!' : 'PIN parental removido.',
                    });
                  }}
                >
                  Salvar PIN
                </button>
              </div>
            </div>
          )}

          {tab === 'ACCOUNT' && (
            <>
              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ fontWeight: 700, fontSize: 15 }}>Conta &amp; Sincronização Nuvem</div>
                <div style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>
                  {accountEmail
                    ? `Conectado: ${accountEmail}`
                    : pairedAccount
                    ? `Pareado com: ${pairedAccount.displayName || pairedAccount.email || pairedAccount.uid}`
                    : isGuest
                    ? 'Modo Convidado (somente local)'
                    : 'Não autenticado'}
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {isSignedInFirebase || pairedAccount ? (
                    <button type="button" className="cs-btn-primary" onClick={handleSync}>
                      <Cloud size={16} /> Sincronizar Agora
                    </button>
                  ) : (
                    <button type="button" className="cs-btn-primary" onClick={onSignInGoogle}>
                      Entrar com Google
                    </button>
                  )}
                  <button type="button" className="cs-btn-outline" onClick={onSignOut}>
                    <LogOut size={16} /> Sair / Trocar Conta
                  </button>
                </div>
              </div>

              {isSignedInFirebase && (
                <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 700, fontSize: 14 }}>
                    <Smartphone size={16} color="var(--cs-primary)" /> Conectar TV / Outro iPhone
                  </div>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <input
                      className="cs-input"
                      placeholder="Ex: ABC-123"
                      value={pairCodeInput}
                      onChange={(e) => setPairCodeInput(e.target.value.toUpperCase())}
                    />
                    <button type="button" className="cs-btn-primary" onClick={handleApproveCode}>
                      Aprovar
                    </button>
                  </div>
                </div>
              )}

              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ fontWeight: 700, fontSize: 14 }}>Backup JSON Local</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <button type="button" className="cs-btn-outline" onClick={handleExport}>
                    <Download size={15} /> Exportar Backup
                  </button>
                  <button type="button" className="cs-btn-outline" onClick={handleImport}>
                    <Upload size={15} /> Importar Texto JSON
                  </button>
                </div>
                <textarea
                  className="cs-input"
                  rows={3}
                  placeholder="Cole aqui um backup JSON do CineStream para restaurar..."
                  value={backupText}
                  onChange={(e) => setBackupText(e.target.value)}
                  style={{ resize: 'vertical', fontSize: 12 }}
                />
              </div>

              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ fontWeight: 700, fontSize: 14 }}>
                  Atualizações Oficiais (v{APP_VERSION})
                </div>
                <div style={{ fontSize: 12, color: 'var(--cs-text-muted)', wordBreak: 'break-all' }}>
                  {githubUpdateUrl}
                </div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="cs-btn-primary"
                    onClick={() => onCheckUpdates()}
                    disabled={updateState.kind === 'CHECKING'}
                  >
                    <RefreshCw size={15} />
                    {updateState.kind === 'CHECKING' ? 'Verificando...' : 'Verificar Atualizações'}
                  </button>
                  <a
                    href={DEFAULT_GITHUB_RELEASES_LATEST_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="cs-btn-outline"
                    style={{ textDecoration: 'none' }}
                  >
                    <ExternalLink size={15} /> Releases GitHub
                  </a>
                </div>
                {updateState.kind === 'UP_TO_DATE' && (
                  <div style={{ fontSize: 12.5, color: 'var(--cs-emerald)' }}>
                    Você já está na versão mais recente (v{updateState.versionName}).
                  </div>
                )}
                {updateState.kind === 'UPDATE_AVAILABLE' && (
                  <div style={{ fontSize: 12.5, color: 'var(--cs-amber)' }}>
                    Nova versão disponível: <strong>v{updateState.latestVersion}</strong>! {updateState.releaseNotes}
                  </div>
                )}
                {updateState.kind === 'ERROR' && (
                  <div style={{ fontSize: 12.5, color: '#fca5a5' }}>{updateState.message}</div>
                )}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
};

const ToggleRow: React.FC<{ label: string; checked: boolean; onToggle: () => void }> = ({
  label,
  checked,
  onToggle,
}) => (
  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
    <span style={{ fontSize: 13.5 }}>{label}</span>
    <button
      type="button"
      className={`cs-pill ${checked ? 'active' : ''}`}
      onClick={onToggle}
      style={{ minWidth: 74, justifyContent: 'center' }}
    >
      {checked ? 'Ligado' : 'Desligado'}
    </button>
  </div>
);
