import React from 'react';
import { X, ExternalLink } from 'lucide-react';
import { sanitizeExternalUrl } from '../types/models';

interface TrailerModalProps {
  title: string;
  youtubeSource: string;
  onClose: () => void;
}

function extractYoutubeId(raw: string): string | null {
  const trimmed = raw.trim();
  if (/^[a-zA-Z0-9_-]{11}$/.test(trimmed)) return trimmed;
  try {
    const parsed = new URL(trimmed);
    if (parsed.hostname.includes('youtu.be')) {
      return parsed.pathname.replace('/', '').slice(0, 11) || null;
    }
    const v = parsed.searchParams.get('v');
    if (v) return v.slice(0, 11);
    const parts = parsed.pathname.split('/');
    const embedIdx = parts.indexOf('embed');
    if (embedIdx >= 0 && parts[embedIdx + 1]) return parts[embedIdx + 1].slice(0, 11);
  } catch {
    // Not a full URL
  }
  return null;
}

export const TrailerModal: React.FC<TrailerModalProps> = ({ title, youtubeSource, onClose }) => {
  const videoId = extractYoutubeId(youtubeSource);
  const watchUrl = videoId
    ? `https://www.youtube.com/watch?v=${videoId}`
    : sanitizeExternalUrl(youtubeSource);

  return (
    <div className="cs-modal-backdrop" role="dialog" aria-modal="true" onClick={onClose}>
      <div
        className="cs-modal-sheet"
        style={{ maxWidth: 820 }}
        onClick={(e) => e.stopPropagation()}
      >
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '12px 16px',
            borderBottom: '1px solid var(--cs-border)',
          }}
        >
          <div style={{ minWidth: 0 }}>
            <h3 className="font-display" style={{ fontSize: 16, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
              Trailer — {title}
            </h3>
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            {watchUrl && (
              <a
                href={watchUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="cs-icon-btn"
                aria-label="Abrir no YouTube"
              >
                <ExternalLink size={18} />
              </a>
            )}
            <button type="button" className="cs-icon-btn" onClick={onClose} aria-label="Fechar trailer">
              <X size={20} />
            </button>
          </div>
        </div>
        <div style={{ position: 'relative', width: '100%', aspectRatio: '16 / 9', background: '#000' }}>
          {videoId ? (
            <iframe
              title={`Trailer ${title}`}
              src={`https://www.youtube-nocookie.com/embed/${videoId}?playsinline=1&autoplay=1&rel=0`}
              style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', border: 0 }}
              allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
              allowFullScreen
            />
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', height: '100%', gap: 12, padding: 20, textAlign: 'center' }}>
              <p style={{ color: 'var(--cs-text-muted)', margin: 0 }}>
                Não foi possível incorporar este trailer automaticamente.
              </p>
              {watchUrl && (
                <a href={watchUrl} target="_blank" rel="noopener noreferrer" className="cs-btn-primary">
                  <ExternalLink size={16} /> Abrir externamente
                </a>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
