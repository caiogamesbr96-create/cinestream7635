import React from 'react';
import { Download, Play, Trash2, Info, CheckCircle2, AlertTriangle, Loader2 } from 'lucide-react';
import { DownloadedItem, formatBytes } from '../types/models';

interface DownloadsViewProps {
  downloads: DownloadedItem[];
  onPlay: (item: DownloadedItem) => void;
  onRemove: (item: DownloadedItem) => void;
}

export const DownloadsView: React.FC<DownloadsViewProps> = ({ downloads, onPlay, onRemove }) => {
  return (
    <div
      style={{
        padding: '10px calc(16px + var(--safe-right)) 24px calc(16px + var(--safe-left))',
        maxWidth: 920,
        width: '100%',
        margin: '0 auto',
        display: 'flex',
        flexDirection: 'column',
        gap: 14,
      }}
    >
      <div className="cs-card" style={{ borderColor: 'rgba(56,189,248,0.45)', display: 'flex', gap: 10 }}>
        <Info size={20} color="var(--cs-sky)" style={{ flexShrink: 0, marginTop: 2 }} />
        <div style={{ fontSize: 12.5, lineHeight: 1.5, color: 'var(--cs-text-soft)' }}>
          <strong>Armazenamento Offline no iOS:</strong> arquivos diretos <strong>MP4 / M4V</strong> são salvos no diretório protegido <em>Documentos/CineStreamDownloads</em> do app (ou baixados pelo Safari na versão web). Streams <strong>HLS (.m3u8)</strong> fragmentados e <strong>P2P/Magnet</strong> não podem ser baixados diretamente dentro do sandbox WebView da Apple — para esses, reproduza online ou abra no <strong>Outplayer / Infuse / VLC</strong>.
        </div>
      </div>

      {downloads.length === 0 ? (
        <div
          className="cs-card"
          style={{
            padding: 36,
            textAlign: 'center',
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            gap: 10,
          }}
        >
          <Download size={34} color="var(--cs-text-muted)" />
          <h3 className="font-display" style={{ fontSize: 18 }}>Nenhum download salvo</h3>
          <p style={{ margin: 0, fontSize: 13, color: 'var(--cs-text-muted)', maxWidth: 380 }}>
            Abra um filme ou episódio, vá em <strong>Fontes</strong> e toque em <strong>Baixar Offline</strong> em qualquer link MP4/M4V.
          </p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {downloads.map((item) => (
            <div
              key={item.id}
              className="cs-card"
              style={{ display: 'flex', gap: 12, alignItems: 'center' }}
            >
              {item.poster ? (
                <img
                  src={item.poster}
                  alt={item.title}
                  style={{
                    width: 60,
                    height: 90,
                    borderRadius: 10,
                    objectFit: 'cover',
                    flexShrink: 0,
                    border: '1px solid var(--cs-border)',
                  }}
                />
              ) : (
                <div
                  style={{
                    width: 60,
                    height: 90,
                    borderRadius: 10,
                    background: 'var(--cs-card)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    flexShrink: 0,
                  }}
                >
                  <Download size={22} color="var(--cs-text-muted)" />
                </div>
              )}

              <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
                <div style={{ fontWeight: 700, fontSize: 14.5, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                  {item.title}
                  {item.season != null && item.episode != null ? ` • T${item.season}:E${item.episode}` : ''}
                </div>
                <div style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>
                  {item.streamAddonName} • {item.qualityLabel}
                  {item.totalBytes > 0 ? ` • ${formatBytes(item.totalBytes)}` : ''}
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12 }}>
                  {item.status === 'COMPLETED' && (
                    <span style={{ color: 'var(--cs-emerald)', display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                      <CheckCircle2 size={14} /> Pronto offline
                    </span>
                  )}
                  {item.status === 'DOWNLOADING' && (
                    <span style={{ color: 'var(--cs-sky)', display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                      <Loader2 size={14} /> Baixando...
                    </span>
                  )}
                  {item.status === 'FAILED' && (
                    <span style={{ color: '#fca5a5', display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                      <AlertTriangle size={14} /> {item.errorMessage || 'Falhou'}
                    </span>
                  )}
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                {item.status === 'COMPLETED' && (
                  <button type="button" className="cs-icon-btn" onClick={() => onPlay(item)} aria-label="Assistir offline">
                    <Play size={18} color="var(--cs-primary)" fill="var(--cs-primary)" />
                  </button>
                )}
                <button type="button" className="cs-icon-btn" onClick={() => onRemove(item)} aria-label="Remover download">
                  <Trash2 size={17} color="var(--cs-error)" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
