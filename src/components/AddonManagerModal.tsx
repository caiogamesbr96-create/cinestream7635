import React, { useState } from 'react';
import { X, Plus, Trash2, Wifi, RefreshCw, CheckCircle2, AlertCircle, RotateCcw } from 'lucide-react';
import {
  AddonConnectionTestState,
  InstalledAddon,
  RECOMMENDED_OPEN_ADDONS,
  isFeaturedBrAddon,
} from '../types/models';

interface AddonManagerModalProps {
  addons: InstalledAddon[];
  onInstallUrl: (url: string) => Promise<{ ok: boolean; message: string }>;
  onToggleAddon: (manifestUrl: string) => void;
  onRemoveAddon: (manifestUrl: string) => void;
  onTestAddon: (addon: InstalledAddon) => Promise<AddonConnectionTestState>;
  onRestoreCinemeta: () => Promise<void>;
  onClose: () => void;
}

export const AddonManagerModal: React.FC<AddonManagerModalProps> = ({
  addons,
  onInstallUrl,
  onToggleAddon,
  onRemoveAddon,
  onTestAddon,
  onRestoreCinemeta,
  onClose,
}) => {
  const [tab, setTab] = useState<'INSTALLED' | 'CATALOG'>('INSTALLED');
  const [urlInput, setUrlInput] = useState('');
  const [installing, setInstalling] = useState(false);
  const [feedback, setFeedback] = useState<{ ok: boolean; message: string } | null>(null);
  const [testResults, setTestResults] = useState<Record<string, AddonConnectionTestState>>({});

  const hasCinemeta = addons.some((a) => a.manifestUrl.includes('v3-cinemeta'));

  const handleInstall = async (targetUrl?: string) => {
    const clean = (targetUrl ?? urlInput).trim();
    if (!clean) return;
    setInstalling(true);
    setFeedback(null);
    const res = await onInstallUrl(clean);
    setFeedback(res);
    if (res.ok && !targetUrl) setUrlInput('');
    setInstalling(false);
  };

  const handleTest = async (addon: InstalledAddon) => {
    setTestResults((prev) => ({
      ...prev,
      [addon.manifestUrl]: {
        isTesting: true,
        success: null,
        catalogCount: 0,
        streamCount: 0,
        supportsStreams: false,
      },
    }));
    const result = await onTestAddon(addon);
    setTestResults((prev) => ({ ...prev, [addon.manifestUrl]: result }));
  };

  return (
    <div className="cs-modal-backdrop" role="dialog" aria-modal="true" onClick={onClose}>
      <div className="cs-modal-sheet" style={{ maxWidth: 780 }} onClick={(e) => e.stopPropagation()}>
        {/* Header */}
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
              Gerenciador de Addons
            </h2>
            <div style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>
              {addons.filter((a) => a.isEnabled).length} de {addons.length} ativos • Stremio SDK v3
            </div>
          </div>
          <button type="button" className="cs-icon-btn" onClick={onClose} aria-label="Fechar addons">
            <X size={20} />
          </button>
        </div>

        {/* Add URL bar + Tabs */}
        <div style={{ padding: '12px 16px', borderBottom: '1px solid var(--cs-border)', display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="cs-input"
              placeholder="Cole o link manifest.json (https:// ou stremio://)"
              value={urlInput}
              onChange={(e) => setUrlInput(e.target.value)}
              style={{ flex: 1 }}
            />
            <button
              type="button"
              className="cs-btn-primary"
              disabled={installing || !urlInput.trim()}
              onClick={() => handleInstall()}
            >
              {installing ? <span className="cs-spinner" style={{ width: 16, height: 16, borderWidth: 2 }} /> : <Plus size={18} />}
              <span>Instalar</span>
            </button>
          </div>

          {feedback && (
            <div
              style={{
                padding: '8px 12px',
                borderRadius: 10,
                fontSize: 12.5,
                background: feedback.ok ? 'rgba(16,185,129,0.14)' : 'rgba(239,68,68,0.14)',
                border: `1px solid ${feedback.ok ? 'var(--cs-emerald)' : 'var(--cs-error)'}`,
                color: feedback.ok ? 'var(--cs-emerald)' : '#fca5a5',
              }}
            >
              {feedback.message}
            </div>
          )}

          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
            <button
              type="button"
              className={`cs-pill ${tab === 'INSTALLED' ? 'active' : ''}`}
              onClick={() => setTab('INSTALLED')}
            >
              Instalados ({addons.length})
            </button>
            <button
              type="button"
              className={`cs-pill ${tab === 'CATALOG' ? 'active' : ''}`}
              onClick={() => setTab('CATALOG')}
            >
              Addons Abertos ({RECOMMENDED_OPEN_ADDONS.length})
            </button>
            {!hasCinemeta && (
              <button type="button" className="cs-pill" onClick={onRestoreCinemeta}>
                <RotateCcw size={13} /> Restaurar Cinemeta
              </button>
            )}
          </div>
        </div>

        {/* Scroll body */}
        <div style={{ flex: 1, overflowY: 'auto', padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
          {tab === 'INSTALLED'
            ? addons.map((addon) => {
                const test = testResults[addon.manifestUrl];
                const featured = isFeaturedBrAddon(addon);
                return (
                  <div key={addon.manifestUrl} className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                    <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 10 }}>
                      <div style={{ minWidth: 0 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                          <span style={{ fontWeight: 700, fontSize: 15 }}>{addon.manifest.name}</span>
                          <span className="cs-badge" style={{ background: 'var(--cs-card)', color: 'var(--cs-text-muted)' }}>
                            v{addon.manifest.version}
                          </span>
                          {featured && (
                            <span className="cs-badge" style={{ background: 'rgba(16,185,129,0.16)', color: 'var(--cs-emerald)' }}>
                              PT-BR
                            </span>
                          )}
                        </div>
                        <p style={{ margin: '4px 0 0', fontSize: 12.5, color: 'var(--cs-text-muted)', lineHeight: 1.4 }}>
                          {addon.manifest.description || addon.manifestUrl}
                        </p>
                        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 5, marginTop: 6 }}>
                          {addon.manifest.resources.map((r) => (
                            <span
                              key={r.name}
                              className="cs-badge"
                              style={{ background: 'var(--cs-card)', border: '1px solid var(--cs-border)', color: 'var(--cs-text-soft)' }}
                            >
                              {r.name}
                            </span>
                          ))}
                        </div>
                      </div>

                      <button
                        type="button"
                        className={`cs-pill ${addon.isEnabled ? 'active' : ''}`}
                        onClick={() => onToggleAddon(addon.manifestUrl)}
                      >
                        {addon.isEnabled ? 'Ativo' : 'Pausado'}
                      </button>
                    </div>

                    {test && (
                      <div
                        style={{
                          padding: '8px 10px',
                          borderRadius: 10,
                          fontSize: 12,
                          display: 'flex',
                          alignItems: 'center',
                          gap: 8,
                          background: test.isTesting
                            ? 'var(--cs-card)'
                            : test.success
                            ? 'rgba(16,185,129,0.12)'
                            : 'rgba(239,68,68,0.12)',
                          color: test.isTesting
                            ? 'var(--cs-text-muted)'
                            : test.success
                            ? 'var(--cs-emerald)'
                            : '#fca5a5',
                        }}
                      >
                        {test.isTesting ? (
                          <RefreshCw size={14} />
                        ) : test.success ? (
                          <CheckCircle2 size={14} />
                        ) : (
                          <AlertCircle size={14} />
                        )}
                        <span>{test.isTesting ? 'Testando conexão...' : test.message}</span>
                      </div>
                    )}

                    <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                      <button
                        type="button"
                        className="cs-btn-outline"
                        style={{ minHeight: 40, padding: '6px 12px' }}
                        onClick={() => handleTest(addon)}
                      >
                        <Wifi size={14} /> Testar Conexão
                      </button>
                      <button
                        type="button"
                        className="cs-btn-outline"
                        style={{ minHeight: 40, padding: '6px 12px', color: 'var(--cs-error)', borderColor: 'rgba(239,68,68,0.4)' }}
                        onClick={() => onRemoveAddon(addon.manifestUrl)}
                      >
                        <Trash2 size={14} /> Remover
                      </button>
                    </div>
                  </div>
                );
              })
            : RECOMMENDED_OPEN_ADDONS.map((rec) => {
                const alreadyInstalled =
                  rec.manifestUrl != null &&
                  addons.some((a) => a.manifestUrl.toLowerCase() === rec.manifestUrl!.toLowerCase());
                return (
                  <div key={rec.id} className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                        <span style={{ fontWeight: 700, fontSize: 15 }}>{rec.name}</span>
                        <span
                          className="cs-badge"
                          style={{ background: 'var(--cs-primary-soft)', color: 'var(--cs-primary)' }}
                        >
                          {rec.badge}
                        </span>
                      </div>
                      {rec.manifestUrl && (
                        <button
                          type="button"
                          className={alreadyInstalled ? 'cs-btn-outline' : 'cs-btn-primary'}
                          style={{ minHeight: 40, padding: '6px 12px' }}
                          disabled={alreadyInstalled || installing}
                          onClick={() => handleInstall(rec.manifestUrl!)}
                        >
                          {alreadyInstalled ? 'Instalado' : 'Instalar'}
                        </button>
                      )}
                    </div>
                    <p style={{ margin: 0, fontSize: 12.5, color: 'var(--cs-text-muted)', lineHeight: 1.4 }}>
                      {rec.description}
                    </p>
                    <div style={{ display: 'flex', gap: 5, flexWrap: 'wrap' }}>
                      {rec.tags.map((t) => (
                        <span key={t} className="cs-badge" style={{ background: 'var(--cs-card)', color: 'var(--cs-text-soft)' }}>
                          {t}
                        </span>
                      ))}
                    </div>
                  </div>
                );
              })}
        </div>
      </div>
    </div>
  );
};
