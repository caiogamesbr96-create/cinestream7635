import React, { useEffect, useMemo, useRef, useState } from 'react';
import Hls from 'hls.js';
import {
  ArrowLeft,
  Play,
  Pause,
  RotateCcw,
  RotateCw,
  Maximize2,
  Minimize2,
  Lock,
  Unlock,
  Subtitles,
  Layers,
  FastForward,
  ExternalLink,
  Clock,
  SkipForward,
} from 'lucide-react';
import {
  PlayerAdvancedSettings,
  ResolvedStream,
  SubtitleTrack,
  VideoAspectRatio,
  formatDuration,
} from '../types/models';
import { StremioApiClient } from '../services/stremioApi';

interface VideoPlayerModalProps {
  title: string;
  subtitleLabel?: string;
  playbackUrl: string;
  isHlsHint: boolean;
  initialPositionMs: number;
  settings: PlayerAdvancedSettings;
  availableStreams: ResolvedStream[];
  availableSubtitles: SubtitleTrack[];
  initialSubtitle: SubtitleTrack | null;
  hasNextEpisode: boolean;
  apiClient: StremioApiClient;
  onSaveProgress: (positionMs: number, durationMs: number) => void;
  onSelectStream: (stream: ResolvedStream) => void;
  onNextEpisode: () => void;
  onClose: () => void;
}

const SPEEDS = [0.75, 1, 1.25, 1.5, 2];
const SLEEP_OPTIONS = [0, 15, 30, 60];

export const VideoPlayerModal: React.FC<VideoPlayerModalProps> = ({
  title,
  subtitleLabel,
  playbackUrl,
  isHlsHint,
  initialPositionMs,
  settings,
  availableStreams,
  availableSubtitles,
  initialSubtitle,
  hasNextEpisode,
  apiClient,
  onSaveProgress,
  onSelectStream,
  onNextEpisode,
  onClose,
}) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const containerRef = useRef<HTMLDivElement | null>(null);
  const hlsRef = useRef<Hls | null>(null);
  const hideControlsTimer = useRef<number | null>(null);
  const vttBlobRef = useRef<string | null>(null);

  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [showControls, setShowControls] = useState(true);
  const [isLocked, setIsLocked] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [aspect, setAspect] = useState<VideoAspectRatio>('FIT');
  const [speed, setSpeed] = useState(1);
  const [sleepMinutes, setSleepMinutes] = useState(0);
  const [activePanel, setActivePanel] = useState<'NONE' | 'SOURCES' | 'SUBS' | 'MORE'>('NONE');
  const [activeSubtitle, setActiveSubtitle] = useState<SubtitleTrack | null>(initialSubtitle);
  const [subtitleBlobUrl, setSubtitleBlobUrl] = useState<string | null>(null);
  const [subError, setSubError] = useState<string | null>(null);

  const scheduleHideControls = () => {
    if (hideControlsTimer.current) window.clearTimeout(hideControlsTimer.current);
    hideControlsTimer.current = window.setTimeout(() => {
      if (activePanel === 'NONE') setShowControls(false);
    }, 3800);
  };

  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;

    setErrorMsg(null);
    setIsBuffering(true);
    setCurrentTime(0);

    if (hlsRef.current) {
      hlsRef.current.destroy();
      hlsRef.current = null;
    }

    const isHls = isHlsHint || /\.m3u8(\?|$)/i.test(playbackUrl);
    const nativeHls = Boolean(video.canPlayType('application/vnd.apple.mpegurl'));

    const restorePos = () => {
      if (initialPositionMs > 5000 && Number.isFinite(video.duration) && video.duration > 10) {
        const target = Math.min(video.duration - 4, initialPositionMs / 1000);
        if (target > 0) video.currentTime = target;
      }
    };

    if (isHls && !nativeHls && Hls.isSupported()) {
      const hls = new Hls({ enableWorker: true, lowLatencyMode: false });
      hlsRef.current = hls;
      hls.loadSource(playbackUrl);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        restorePos();
        video.play().catch(() => {});
      });
      hls.on(Hls.Events.ERROR, (_ev, data) => {
        if (data.fatal) {
          setErrorMsg(
            'Não foi possível reproduzir este stream HLS no navegador. Tente outra fonte ou abra no VLC/Outplayer.',
          );
          setIsBuffering(false);
        }
      });
    } else {
      video.src = playbackUrl;
      video.addEventListener('loadedmetadata', restorePos, { once: true });
      video.play().catch(() => {});
    }

    return () => {
      if (hlsRef.current) {
        hlsRef.current.destroy();
        hlsRef.current = null;
      }
    };
  }, [playbackUrl, isHlsHint, initialPositionMs]);

  useEffect(() => {
    let cancelled = false;
    if (vttBlobRef.current) {
      URL.revokeObjectURL(vttBlobRef.current);
      vttBlobRef.current = null;
    }
    setSubtitleBlobUrl(null);
    setSubError(null);

    if (!activeSubtitle) return;

    apiClient
      .fetchSubtitleAsVttBlobUrl(activeSubtitle.url)
      .then((blobUrl) => {
        if (cancelled) {
          URL.revokeObjectURL(blobUrl);
          return;
        }
        vttBlobRef.current = blobUrl;
        setSubtitleBlobUrl(blobUrl);
      })
      .catch(() => {
        if (!cancelled) setSubError('Falha ao carregar legenda (CORS ou link expirado).');
      });

    return () => {
      cancelled = true;
    };
  }, [activeSubtitle, apiClient]);

  useEffect(() => {
    if (videoRef.current) videoRef.current.playbackRate = speed;
  }, [speed]);

  useEffect(() => {
    if (sleepMinutes <= 0) return;
    const t = window.setTimeout(() => {
      videoRef.current?.pause();
      setSleepMinutes(0);
    }, sleepMinutes * 60 * 1000);
    return () => window.clearTimeout(t);
  }, [sleepMinutes]);

  useEffect(() => {
    const id = window.setInterval(() => {
      const v = videoRef.current;
      if (v && v.currentTime > 3 && Number.isFinite(v.duration) && v.duration > 0) {
        onSaveProgress(v.currentTime * 1000, v.duration * 1000);
      }
    }, 8000);
    return () => {
      window.clearInterval(id);
      const v = videoRef.current;
      if (v && v.currentTime > 3 && Number.isFinite(v.duration) && v.duration > 0) {
        onSaveProgress(v.currentTime * 1000, v.duration * 1000);
      }
      if (vttBlobRef.current) URL.revokeObjectURL(vttBlobRef.current);
      if (hideControlsTimer.current) window.clearTimeout(hideControlsTimer.current);
    };
  }, [onSaveProgress]);

  const objectFitStyle = useMemo<React.CSSProperties['objectFit']>(() => {
    if (aspect === 'FILL') return 'cover';
    if (aspect === 'STRETCH') return 'fill';
    return 'contain';
  }, [aspect]);

  const subtitleCssSize =
    settings.subtitleSize === 'SMALL'
      ? '14px'
      : settings.subtitleSize === 'LARGE'
      ? '21px'
      : settings.subtitleSize === 'EXTRA_LARGE'
      ? '25px'
      : '17px';

  const subtitleCssColor =
    settings.subtitleColor === 'YELLOW'
      ? '#fde047'
      : settings.subtitleColor === 'CYAN'
      ? '#67e8f9'
      : '#ffffff';

  const togglePlay = () => {
    const v = videoRef.current;
    if (!v) return;
    if (v.paused) v.play().catch(() => {});
    else v.pause();
    scheduleHideControls();
  };

  const seekBy = (deltaSec: number) => {
    const v = videoRef.current;
    if (!v) return;
    v.currentTime = Math.max(0, Math.min(v.duration || 0, v.currentTime + deltaSec));
    scheduleHideControls();
  };

  const toggleFullscreen = async () => {
    const el = containerRef.current;
    const video = videoRef.current as (HTMLVideoElement & { webkitEnterFullscreen?: () => void }) | null;
    if (document.fullscreenElement) {
      await document.exitFullscreen().catch(() => {});
      setIsFullscreen(false);
    } else if (el?.requestFullscreen) {
      await el.requestFullscreen().catch(() => {
        video?.webkitEnterFullscreen?.();
      });
      setIsFullscreen(true);
    } else if (video?.webkitEnterFullscreen) {
      video.webkitEnterFullscreen();
    }
  };

  return (
    <div
      ref={containerRef}
      className="cs-player-overlay"
      onClick={() => {
        if (activePanel !== 'NONE') return;
        setShowControls((v) => !v);
        scheduleHideControls();
      }}
    >
      <style>{`
        .cs-player-video::cue {
          font-size: ${subtitleCssSize};
          color: ${subtitleCssColor};
          background: ${
            settings.subtitleBackground === 'BLACK_BOX'
              ? 'rgba(0,0,0,0.82)'
              : settings.subtitleBackground === 'TRANSPARENT'
              ? 'transparent'
              : 'rgba(0,0,0,0.45)'
          };
          text-shadow: 0 2px 6px rgba(0,0,0,0.9);
        }
      `}</style>

      <video
        ref={videoRef}
        className="cs-player-video"
        playsInline
        webkit-playsinline="true"
        crossOrigin="anonymous"
        style={{
          width: '100%',
          height: '100%',
          objectFit: objectFitStyle,
          aspectRatio: aspect === 'RATIO_16_9' ? '16 / 9' : undefined,
          background: '#000',
        }}
        onPlay={() => {
          setIsPlaying(true);
          setIsBuffering(false);
        }}
        onPause={() => setIsPlaying(false)}
        onWaiting={() => setIsBuffering(true)}
        onCanPlay={() => setIsBuffering(false)}
        onTimeUpdate={(e) => setCurrentTime(e.currentTarget.currentTime)}
        onLoadedMetadata={(e) => setDuration(e.currentTarget.duration || 0)}
        onEnded={() => {
          if (hasNextEpisode && settings.autoPlayNextEpisode) onNextEpisode();
        }}
        onError={() => {
          setErrorMsg(
            'Falha ao decodificar este vídeo no player iOS (codec ou CORS). Tente outra fonte ou abra em VLC / Outplayer.',
          );
          setIsBuffering(false);
        }}
      >
        {subtitleBlobUrl && (
          <track
            kind="subtitles"
            label={activeSubtitle?.displayLang ?? 'Legenda'}
            srcLang={activeSubtitle?.lang ?? 'pt'}
            src={subtitleBlobUrl}
            default
          />
        )}
      </video>

      {isBuffering && !errorMsg && (
        <div style={{ position: 'absolute', pointerEvents: 'none' }}>
          <span className="cs-spinner" style={{ width: 42, height: 42, borderWidth: 4 }} />
        </div>
      )}

      {errorMsg && (
        <div
          className="cs-card"
          style={{
            position: 'absolute',
            maxWidth: 420,
            margin: 16,
            textAlign: 'center',
            display: 'flex',
            flexDirection: 'column',
            gap: 12,
            background: 'rgba(16,18,25,0.95)',
          }}
          onClick={(e) => e.stopPropagation()}
        >
          <p style={{ margin: 0, fontSize: 13.5, lineHeight: 1.45 }}>{errorMsg}</p>
          <div style={{ display: 'flex', gap: 8, justifyContent: 'center', flexWrap: 'wrap' }}>
            <a href={`outplayer://${playbackUrl}`} className="cs-btn-primary" style={{ textDecoration: 'none' }}>
              <ExternalLink size={15} /> Outplayer
            </a>
            <a href={`vlc://${playbackUrl}`} className="cs-btn-outline" style={{ textDecoration: 'none' }}>
              <ExternalLink size={15} /> VLC
            </a>
            <button type="button" className="cs-btn-outline" onClick={onClose}>
              Fechar
            </button>
          </div>
        </div>
      )}

      {/* Lock Toggle Only when Locked */}
      {isLocked && (
        <button
          type="button"
          className="cs-icon-btn"
          style={{ position: 'absolute', top: 'calc(16px + var(--safe-top))', right: 'calc(16px + var(--safe-right))', background: 'rgba(0,0,0,0.65)' }}
          onClick={(e) => {
            e.stopPropagation();
            setIsLocked(false);
            setShowControls(true);
          }}
          aria-label="Desbloquear controles"
        >
          <Unlock size={20} color="#fff" />
        </button>
      )}

      {/* Full Controls Overlay */}
      {!isLocked && showControls && (
        <div
          style={{
            position: 'absolute',
            inset: 0,
            background:
              'linear-gradient(180deg, rgba(0,0,0,0.72) 0%, transparent 25%, transparent 65%, rgba(0,0,0,0.84) 100%)',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'space-between',
            padding:
              'calc(14px + var(--safe-top)) calc(16px + var(--safe-right)) calc(16px + var(--safe-bottom)) calc(16px + var(--safe-left))',
          }}
          onClick={(e) => e.stopPropagation()}
        >
          {/* Top bar */}
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
            <button
              type="button"
              className="cs-icon-btn"
              style={{ background: 'rgba(0,0,0,0.55)', borderColor: 'rgba(255,255,255,0.22)' }}
              onClick={onClose}
              aria-label="Fechar player"
            >
              <ArrowLeft size={20} color="#fff" />
            </button>
            <div style={{ minWidth: 0, flex: 1, textAlign: 'center' }}>
              <div style={{ fontWeight: 700, fontSize: 15, color: '#fff', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                {title}
              </div>
              {subtitleLabel && (
                <div style={{ fontSize: 12, color: 'rgba(255,255,255,0.75)' }}>{subtitleLabel}</div>
              )}
            </div>
            <button
              type="button"
              className="cs-icon-btn"
              style={{ background: 'rgba(0,0,0,0.55)', borderColor: 'rgba(255,255,255,0.22)' }}
              onClick={() => setIsLocked(true)}
              aria-label="Bloquear toques"
            >
              <Lock size={18} color="#fff" />
            </button>
          </div>

          {/* Center playback buttons */}
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 28 }}>
            <button
              type="button"
              className="cs-icon-btn"
              style={{ width: 54, height: 54, background: 'rgba(0,0,0,0.5)', borderColor: 'rgba(255,255,255,0.25)' }}
              onClick={() => seekBy(-10)}
              aria-label="Voltar 10 segundos"
            >
              <RotateCcw size={24} color="#fff" />
            </button>
            <button
              type="button"
              className="cs-icon-btn"
              style={{ width: 70, height: 70, background: 'var(--cs-primary)', border: 'none' }}
              onClick={togglePlay}
              aria-label={isPlaying ? 'Pausar' : 'Reproduzir'}
            >
              {isPlaying ? <Pause size={32} color="#fff" fill="#fff" /> : <Play size={32} color="#fff" fill="#fff" />}
            </button>
            <button
              type="button"
              className="cs-icon-btn"
              style={{ width: 54, height: 54, background: 'rgba(0,0,0,0.5)', borderColor: 'rgba(255,255,255,0.25)' }}
              onClick={() => seekBy(10)}
              aria-label="Avançar 10 segundos"
            >
              <RotateCw size={24} color="#fff" />
            </button>
          </div>

          {/* Bottom scrubber & actions */}
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, color: '#fff', fontSize: 12 }}>
              <span>{formatDuration(currentTime * 1000)}</span>
              <input
                type="range"
                min={0}
                max={Math.max(duration, 1)}
                step={0.5}
                value={Math.min(currentTime, Math.max(duration, 1))}
                onChange={(e) => {
                  const t = Number(e.target.value);
                  setCurrentTime(t);
                  if (videoRef.current) videoRef.current.currentTime = t;
                }}
                style={{ flex: 1, accentColor: 'var(--cs-primary)', minHeight: 28 }}
              />
              <span>{formatDuration(duration * 1000)}</span>
            </div>

            {subError && <div style={{ fontSize: 11.5, color: '#fca5a5', textAlign: 'center' }}>{subError}</div>}

            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {settings.showSkipIntroButton && (
                  <button
                    type="button"
                    className="cs-pill"
                    style={{ background: 'rgba(0,0,0,0.6)', color: '#fff' }}
                    onClick={() => seekBy(85)}
                  >
                    <FastForward size={14} /> +85s
                  </button>
                )}
                {hasNextEpisode && (
                  <button
                    type="button"
                    className="cs-pill"
                    style={{ background: 'rgba(229,9,20,0.85)', color: '#fff', borderColor: 'transparent' }}
                    onClick={onNextEpisode}
                  >
                    <SkipForward size={14} /> Próximo Ep.
                  </button>
                )}
                <button
                  type="button"
                  className="cs-pill"
                  style={{ background: 'rgba(0,0,0,0.6)', color: '#fff' }}
                  onClick={() => setActivePanel(activePanel === 'SOURCES' ? 'NONE' : 'SOURCES')}
                >
                  <Layers size={14} /> Fontes
                </button>
                <button
                  type="button"
                  className="cs-pill"
                  style={{ background: 'rgba(0,0,0,0.6)', color: '#fff' }}
                  onClick={() => setActivePanel(activePanel === 'SUBS' ? 'NONE' : 'SUBS')}
                >
                  <Subtitles size={14} /> Legendas
                </button>
              </div>

              <div style={{ display: 'flex', gap: 8 }}>
                <button
                  type="button"
                  className="cs-pill"
                  style={{ background: 'rgba(0,0,0,0.6)', color: '#fff' }}
                  onClick={() => setActivePanel(activePanel === 'MORE' ? 'NONE' : 'MORE')}
                >
                  <Clock size={14} /> {speed}x
                </button>
                <button
                  type="button"
                  className="cs-icon-btn"
                  style={{ background: 'rgba(0,0,0,0.6)', borderColor: 'rgba(255,255,255,0.22)' }}
                  onClick={toggleFullscreen}
                  aria-label="Tela cheia"
                >
                  {isFullscreen ? <Minimize2 size={18} color="#fff" /> : <Maximize2 size={18} color="#fff" />}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Side / Sheet Panel */}
      {activePanel !== 'NONE' && (
        <div
          className="cs-modal-backdrop"
          style={{ zIndex: 100 }}
          onClick={(e) => {
            e.stopPropagation();
            setActivePanel('NONE');
          }}
        >
          <div className="cs-modal-sheet" style={{ maxWidth: 480 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10, overflowY: 'auto' }}>
              <h3 className="font-display" style={{ fontSize: 17 }}>
                {activePanel === 'SOURCES'
                  ? 'Trocar Fonte'
                  : activePanel === 'SUBS'
                  ? 'Legendas (WebVTT)'
                  : 'Ajustes de Reprodução'}
              </h3>

              {activePanel === 'SOURCES' &&
                availableStreams
                  .filter((s) => s.isDirectPlayable && s.url)
                  .map((s) => (
                    <button
                      key={s.id}
                      type="button"
                      className="cs-card"
                      style={{ textAlign: 'left', display: 'flex', flexDirection: 'column', gap: 4 }}
                      onClick={() => {
                        onSelectStream(s);
                        setActivePanel('NONE');
                      }}
                    >
                      <span className="cs-badge" style={{ alignSelf: 'flex-start', background: 'var(--cs-primary-soft)', color: 'var(--cs-primary)' }}>
                        [{s.addonName}] • {s.kind}
                      </span>
                      <span style={{ fontWeight: 700, fontSize: 13.5 }}>{s.name}</span>
                    </button>
                  ))}

              {activePanel === 'SUBS' && (
                <>
                  <button
                    type="button"
                    className={`cs-btn-outline ${activeSubtitle == null ? 'cs-btn-primary' : ''}`}
                    onClick={() => {
                      setActiveSubtitle(null);
                      setActivePanel('NONE');
                    }}
                  >
                    Sem legenda
                  </button>
                  {availableSubtitles.map((sub) => (
                    <button
                      key={sub.id}
                      type="button"
                      className="cs-card"
                      style={{
                        textAlign: 'left',
                        borderColor: activeSubtitle?.id === sub.id ? 'var(--cs-primary)' : 'var(--cs-border)',
                      }}
                      onClick={() => {
                        setActiveSubtitle(sub);
                        setActivePanel('NONE');
                      }}
                    >
                      <div style={{ fontWeight: 700, fontSize: 13.5 }}>{sub.displayLang}</div>
                      <div style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>{sub.addonName}</div>
                    </button>
                  ))}
                </>
              )}

              {activePanel === 'MORE' && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  <div>
                    <div style={{ fontSize: 12.5, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Velocidade</div>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                      {SPEEDS.map((sp) => (
                        <button
                          key={sp}
                          type="button"
                          className={`cs-pill ${speed === sp ? 'active' : ''}`}
                          onClick={() => setSpeed(sp)}
                        >
                          {sp}x
                        </button>
                      ))}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: 12.5, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Proporção de tela</div>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                      {(['FIT', 'FILL', 'STRETCH', 'RATIO_16_9'] as VideoAspectRatio[]).map((a) => (
                        <button
                          key={a}
                          type="button"
                          className={`cs-pill ${aspect === a ? 'active' : ''}`}
                          onClick={() => setAspect(a)}
                        >
                          {a === 'RATIO_16_9' ? '16:9' : a}
                        </button>
                      ))}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: 12.5, color: 'var(--cs-text-muted)', marginBottom: 6 }}>Sleep Timer</div>
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                      {SLEEP_OPTIONS.map((m) => (
                        <button
                          key={m}
                          type="button"
                          className={`cs-pill ${sleepMinutes === m ? 'active' : ''}`}
                          onClick={() => setSleepMinutes(m)}
                        >
                          {m === 0 ? 'Desligado' : `${m} min`}
                        </button>
                      ))}
                    </div>
                  </div>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                    <a href={`outplayer://${playbackUrl}`} className="cs-btn-outline" style={{ textDecoration: 'none' }}>
                      <ExternalLink size={15} /> Abrir no Outplayer
                    </a>
                    <a href={`vlc://${playbackUrl}`} className="cs-btn-outline" style={{ textDecoration: 'none' }}>
                      <ExternalLink size={15} /> Abrir no VLC
                    </a>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
