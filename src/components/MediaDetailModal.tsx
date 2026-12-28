import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  Play,
  Star,
  Bookmark,
  BookmarkCheck,
  Film,
  ExternalLink,
  Download,
  Subtitles,
  RefreshCw,
  AlertCircle,
  CheckCircle2,
  Link2,
} from 'lucide-react';
import {
  DownloadedItem,
  MetaItem,
  ResolvedStream,
  SubtitleTrack,
  VideoEpisode,
  isEpisodicMeta,
  sanitizeExternalUrl,
} from '../types/models';
import { AppStrings } from '../i18n/strings';

interface MediaDetailModalProps {
  meta: MetaItem;
  isLoadingMeta: boolean;
  isFavorite: boolean;
  strings: AppStrings;
  showingSources: boolean;
  selectedEpisode: VideoEpisode | null;
  streams: ResolvedStream[];
  isLoadingStreams: boolean;
  streamsQueriedCount: number;
  streamsError?: string | null;
  subtitles: SubtitleTrack[];
  selectedSubtitle: SubtitleTrack | null;
  downloads: DownloadedItem[];
  onClose: () => void;
  onToggleFavorite: () => void;
  onOpenSourcesForMovie: () => void;
  onOpenSourcesForEpisode: (ep: VideoEpisode) => void;
  onBackFromSources: () => void;
  onReloadStreams: () => void;
  onPlayStream: (stream: ResolvedStream, subtitle: SubtitleTrack | null) => void;
  onSelectSubtitle: (sub: SubtitleTrack | null) => void;
  onDownloadStream: (stream: ResolvedStream) => void;
  onOpenTrailer: (youtubeSource: string) => void;
  onPlayOffline: (dl: DownloadedItem) => void;
}

function buildExternalPlayerUrl(scheme: 'vlc' | 'outplayer' | 'infuse', targetUrl: string): string {
  if (scheme === 'vlc') return `vlc://${targetUrl}`;
  if (scheme === 'outplayer') return `outplayer://${targetUrl}`;
  return `infuse://x-callback-url/play?url=${encodeURIComponent(targetUrl)}`;
}

export const MediaDetailModal: React.FC<MediaDetailModalProps> = ({
  meta,
  isLoadingMeta,
  isFavorite,
  strings,
  showingSources,
  selectedEpisode,
  streams,
  isLoadingStreams,
  streamsQueriedCount,
  streamsError,
  subtitles,
  selectedSubtitle,
  downloads,
  onClose,
  onToggleFavorite,
  onOpenSourcesForMovie,
  onOpenSourcesForEpisode,
  onBackFromSources,
  onReloadStreams,
  onPlayStream,
  onSelectSubtitle,
  onDownloadStream,
  onOpenTrailer,
  onPlayOffline,
}) => {
  const episodic = isEpisodicMeta(meta);
  const seasons = useMemo(() => {
    const s = Array.from(new Set(meta.videos.map((v) => v.season))).sort((a, b) => a - b);
    return s;
  }, [meta.videos]);

  const [activeSeason, setActiveSeason] = useState<number>(() => {
    const firstNonSpecial = seasons.find((s) => s > 0);
    return firstNonSpecial ?? seasons[0] ?? 1;
  });

  const effectiveSeason = seasons.includes(activeSeason)
    ? activeSeason
    : seasons.find((s) => s > 0) ?? seasons[0] ?? 1;

  const episodesInSeason = useMemo(
    () =>
      meta.videos
        .filter((v) => v.season === effectiveSeason)
        .sort((a, b) => a.episode - b.episode),
    [meta.videos, effectiveSeason],
  );

  const matchingDownload = useMemo(() => {
    return downloads.find(
      (d) =>
        d.status === 'COMPLETED' &&
        d.mediaId === meta.id &&
        d.mediaType === meta.type &&
        (selectedEpisode
          ? d.season === selectedEpisode.season && d.episode === selectedEpisode.episode
          : d.season == null && d.episode == null),
    );
  }, [downloads, meta.id, meta.type, selectedEpisode]);

  return (
    <div className="cs-fullscreen-overlay" role="dialog" aria-modal="true">
      {/* Top Bar */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 10,
          padding: 'calc(10px + var(--safe-top)) calc(14px + var(--safe-right)) 10px calc(14px + var(--safe-left))',
          background: 'var(--cs-surface)',
          borderBottom: '1px solid var(--cs-border)',
          flexShrink: 0,
        }}
      >
        <button
          type="button"
          className="cs-btn-outline"
          style={{ minHeight: 44, padding: '6px 12px' }}
          onClick={showingSources ? onBackFromSources : onClose}
        >
          <ArrowLeft size={18} />
          <span>{showingSources ? (episodic ? strings.backToEpisodes : strings.backToDetails) : strings.back}</span>
        </button>

        <div style={{ minWidth: 0, flex: 1, textAlign: 'center' }}>
          <div style={{ fontWeight: 700, fontSize: 14, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
            {showingSources
              ? selectedEpisode
                ? `T${selectedEpisode.season}:E${selectedEpisode.episode} — ${selectedEpisode.title}`
                : meta.name
              : meta.name}
          </div>
        </div>

        <button
          type="button"
          className="cs-icon-btn"
          aria-label={isFavorite ? strings.myListAdded : strings.myListAdd}
          onClick={onToggleFavorite}
        >
          {isFavorite ? <BookmarkCheck size={19} color="var(--cs-primary)" /> : <Bookmark size={19} />}
        </button>
      </div>

      {/* Scrollable Body */}
      <div style={{ flex: 1, overflowY: 'auto', paddingBottom: 'calc(28px + var(--safe-bottom))' }}>
        {!showingSources ? (
          <div>
            {/* Backdrop Banner */}
            <div style={{ position: 'relative', minHeight: 240, maxHeight: 340, overflow: 'hidden', background: 'var(--cs-card)' }}>
              {(meta.background || meta.poster) && (
                <img
                  src={meta.background || meta.poster}
                  alt={meta.name}
                  style={{ width: '100%', height: '100%', minHeight: 240, maxHeight: 340, objectFit: 'cover', display: 'block' }}
                />
              )}
              <div
                style={{
                  position: 'absolute',
                  inset: 0,
                  background: 'linear-gradient(180deg, rgba(9,9,13,0.18) 0%, rgba(9,9,13,0.72) 60%, var(--cs-bg) 100%)',
                }}
              />
              <div
                style={{
                  position: 'absolute',
                  left: 'calc(16px + var(--safe-left))',
                  right: 'calc(16px + var(--safe-right))',
                  bottom: 14,
                  display: 'flex',
                  gap: 14,
                  alignItems: 'flex-end',
                }}
              >
                {meta.poster && (
                  <img
                    src={meta.poster}
                    alt={meta.name}
                    style={{
                      width: 96,
                      height: 144,
                      objectFit: 'cover',
                      borderRadius: 12,
                      border: '1px solid var(--cs-border)',
                      flexShrink: 0,
                    }}
                  />
                )}
                <div style={{ minWidth: 0, display: 'flex', flexDirection: 'column', gap: 6 }}>
                  <h2 className="font-display" style={{ fontSize: 22, fontWeight: 800, color: '#fff', lineHeight: 1.15 }}>
                    {meta.name}
                  </h2>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, alignItems: 'center' }}>
                    {meta.imdbRating && (
                      <span className="cs-rating-pill">
                        <Star size={11} fill="currentColor" /> {meta.imdbRating}
                      </span>
                    )}
                    {meta.releaseInfo && (
                      <span className="cs-badge" style={{ background: 'rgba(255,255,255,0.14)', color: '#fff' }}>
                        {meta.releaseInfo}
                      </span>
                    )}
                    {meta.runtime && (
                      <span className="cs-badge" style={{ background: 'rgba(255,255,255,0.14)', color: '#fff' }}>
                        {meta.runtime}
                      </span>
                    )}
                    <span className="cs-badge" style={{ background: 'var(--cs-primary-soft)', color: 'var(--cs-primary)' }}>
                      {meta.type.toUpperCase()}
                    </span>
                  </div>
                </div>
              </div>
            </div>

            <div
              style={{
                padding: '14px calc(16px + var(--safe-right)) 0 calc(16px + var(--safe-left))',
                maxWidth: 960,
                margin: '0 auto',
                display: 'flex',
                flexDirection: 'column',
                gap: 16,
              }}
            >
              {/* Action Buttons */}
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
                {!episodic && (
                  <button type="button" className="cs-btn-primary" onClick={onOpenSourcesForMovie} style={{ flex: '1 1 200px' }}>
                    <Play size={18} fill="currentColor" /> {strings.watchViewSources}
                  </button>
                )}
                {matchingDownload && !episodic && (
                  <button
                    type="button"
                    className="cs-btn-outline"
                    style={{ borderColor: 'var(--cs-emerald)', color: 'var(--cs-emerald)' }}
                    onClick={() => onPlayOffline(matchingDownload)}
                  >
                    <CheckCircle2 size={17} /> {strings.watchOffline}
                  </button>
                )}
                <button type="button" className="cs-btn-outline" onClick={onToggleFavorite}>
                  {isFavorite ? <BookmarkCheck size={17} color="var(--cs-primary)" /> : <Bookmark size={17} />}
                  <span>{isFavorite ? strings.myListAdded : strings.myListAdd}</span>
                </button>
                {meta.trailers.length > 0 && (
                  <button
                    type="button"
                    className="cs-btn-outline"
                    onClick={() => onOpenTrailer(meta.trailers[0].source)}
                  >
                    <Film size={17} /> Trailer
                  </button>
                )}
              </div>

              {meta.genres.length > 0 && (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                  {meta.genres.map((g) => (
                    <span
                      key={g}
                      className="cs-badge"
                      style={{ background: 'var(--cs-surface-variant)', border: '1px solid var(--cs-border)', color: 'var(--cs-text-soft)' }}
                    >
                      {g}
                    </span>
                  ))}
                </div>
              )}

              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <h3 className="font-display" style={{ fontSize: 15 }}>{strings.detailsSynopsis}</h3>
                {isLoadingMeta && !meta.description ? (
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--cs-text-muted)', fontSize: 13 }}>
                    <span className="cs-spinner" style={{ width: 16, height: 16, borderWidth: 2 }} />
                    Carregando detalhes...
                  </div>
                ) : (
                  <p style={{ margin: 0, fontSize: 13.5, lineHeight: 1.55, color: 'var(--cs-text-soft)' }}>
                    {meta.description || strings.detailsNoSynopsis}
                  </p>
                )}
                {meta.director.length > 0 && (
                  <div style={{ fontSize: 12.5, color: 'var(--cs-text-muted)' }}>
                    <strong style={{ color: 'var(--cs-text)' }}>{strings.detailsDirector}:</strong> {meta.director.join(', ')}
                  </div>
                )}
                {meta.cast.length > 0 && (
                  <div style={{ fontSize: 12.5, color: 'var(--cs-text-muted)' }}>
                    <strong style={{ color: 'var(--cs-text)' }}>{strings.detailsCast}:</strong> {meta.cast.slice(0, 10).join(', ')}
                  </div>
                )}
              </div>

              {/* Episodes (Series & Animes) */}
              {episodic && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
                    <h3 className="font-display" style={{ fontSize: 18 }}>{strings.detailsEpisodes}</h3>
                    {meta.videos.length === 0 && !isLoadingMeta && (
                      <button type="button" className="cs-pill" onClick={onOpenSourcesForMovie}>
                        <Play size={14} /> Buscar fontes diretas
                      </button>
                    )}
                  </div>

                  {isLoadingMeta && meta.videos.length === 0 ? (
                    <div className="cs-card" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                      <span className="cs-spinner" style={{ width: 20, height: 20, borderWidth: 2 }} />
                      <span style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>Buscando temporadas e episódios...</span>
                    </div>
                  ) : seasons.length > 0 ? (
                    <>
                      <div className="cs-pill-row">
                        {seasons.map((s) => (
                          <button
                            key={s}
                            type="button"
                            className={`cs-pill ${effectiveSeason === s ? 'active' : ''}`}
                            onClick={() => setActiveSeason(s)}
                          >
                            {s === 0 ? strings.detailsSpecials : strings.detailsSeason(s)}
                          </button>
                        ))}
                      </div>
                      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                        {episodesInSeason.map((ep) => (
                          <button
                            key={ep.id}
                            type="button"
                            onClick={() => onOpenSourcesForEpisode(ep)}
                            style={{
                              width: '100%',
                              display: 'flex',
                              gap: 12,
                              alignItems: 'center',
                              textAlign: 'left',
                              padding: 10,
                              borderRadius: 14,
                              background: 'var(--cs-surface-variant)',
                              border: '1px solid var(--cs-border)',
                            }}
                          >
                            <div
                              style={{
                                width: 106,
                                aspectRatio: '16 / 9',
                                borderRadius: 10,
                                overflow: 'hidden',
                                background: 'var(--cs-card)',
                                flexShrink: 0,
                                position: 'relative',
                                display: 'flex',
                                alignItems: 'center',
                                justifyContent: 'center',
                              }}
                            >
                              {ep.thumbnail ? (
                                <img
                                  src={ep.thumbnail}
                                  alt={ep.title}
                                  loading="lazy"
                                  style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                                />
                              ) : (
                                <Play size={20} color="var(--cs-text-muted)" />
                              )}
                            </div>
                            <div style={{ minWidth: 0, flex: 1 }}>
                              <div style={{ fontSize: 13.5, fontWeight: 700, color: 'var(--cs-text)' }}>
                                E{ep.episode} • {ep.title}
                              </div>
                              {ep.overview && (
                                <p
                                  style={{
                                    margin: '4px 0 0',
                                    fontSize: 12,
                                    color: 'var(--cs-text-muted)',
                                    display: '-webkit-box',
                                    WebkitLineClamp: 2,
                                    WebkitBoxOrient: 'vertical',
                                    overflow: 'hidden',
                                  }}
                                >
                                  {ep.overview}
                                </p>
                              )}
                            </div>
                            <span
                              style={{
                                width: 38,
                                height: 38,
                                borderRadius: 999,
                                background: 'var(--cs-primary-soft)',
                                color: 'var(--cs-primary)',
                                display: 'flex',
                                alignItems: 'center',
                                justifyContent: 'center',
                                flexShrink: 0,
                              }}
                            >
                              <Play size={16} fill="currentColor" />
                            </span>
                          </button>
                        ))}
                      </div>
                    </>
                  ) : (
                    <div className="cs-card" style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>
                      Lista de episódios indisponível nos metadados. Toque em <strong>Buscar fontes diretas</strong> acima para consultar os addons.
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        ) : (
          /* Dedicated Sources Screen */
          <div
            style={{
              padding: '16px calc(16px + var(--safe-right)) 0 calc(16px + var(--safe-left))',
              maxWidth: 920,
              margin: '0 auto',
              display: 'flex',
              flexDirection: 'column',
              gap: 14,
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
              <div>
                <h2 className="font-display" style={{ fontSize: 21, fontWeight: 800 }}>
                  {strings.streamsTitle}
                </h2>
                <p style={{ margin: '2px 0 0', fontSize: 12.5, color: 'var(--cs-text-muted)' }}>
                  {isLoadingStreams
                    ? strings.streamsLoading
                    : `${strings.streamsOptionsCount(streams.length)} • ${streamsQueriedCount} addon(s) consultado(s)`}
                </p>
              </div>
              <button type="button" className="cs-pill" onClick={onReloadStreams} disabled={isLoadingStreams}>
                <RefreshCw size={14} /> Atualizar Fontes
              </button>
            </div>

            {matchingDownload && (
              <div
                className="cs-card"
                style={{
                  borderColor: 'var(--cs-emerald)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 12,
                }}
              >
                <div>
                  <div style={{ fontWeight: 700, fontSize: 14, color: 'var(--cs-emerald)' }}>
                    Disponível Offline neste dispositivo
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--cs-text-muted)' }}>{matchingDownload.qualityLabel}</div>
                </div>
                <button type="button" className="cs-btn-primary" onClick={() => onPlayOffline(matchingDownload)}>
                  <Play size={16} fill="currentColor" /> {strings.watchOffline}
                </button>
              </div>
            )}

            {/* Subtitles Picker */}
            {subtitles.length > 0 && (
              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13, fontWeight: 700 }}>
                  <Subtitles size={16} color="var(--cs-sky)" />
                  <span>{strings.subtitlesTitle} ({subtitles.length})</span>
                </div>
                <div className="cs-pill-row" style={{ padding: 0 }}>
                  <button
                    type="button"
                    className={`cs-pill ${selectedSubtitle == null ? 'active' : ''}`}
                    onClick={() => onSelectSubtitle(null)}
                  >
                    {strings.subtitlesNone}
                  </button>
                  {subtitles.slice(0, 12).map((sub) => (
                    <button
                      key={sub.id}
                      type="button"
                      className={`cs-pill ${selectedSubtitle?.id === sub.id ? 'active' : ''}`}
                      onClick={() => onSelectSubtitle(sub)}
                    >
                      {sub.displayLang} • {sub.addonName}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Stream List */}
            {isLoadingStreams ? (
              <div className="cs-card" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10, padding: 28 }}>
                <span className="cs-spinner" />
                <span style={{ fontSize: 13, color: 'var(--cs-text-muted)' }}>{strings.streamsLoading}</span>
              </div>
            ) : streams.length === 0 ? (
              <div className="cs-card" style={{ textAlign: 'center', padding: 26, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 8 }}>
                <AlertCircle size={28} color="var(--cs-amber)" />
                <h3 className="font-display" style={{ fontSize: 17 }}>{strings.streamsEmptyTitle}</h3>
                <p style={{ margin: 0, fontSize: 13, color: 'var(--cs-text-muted)', maxWidth: 440 }}>
                  {streamsError || strings.streamsEmptySubtitle}
                </p>
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                {streams.map((stream) => {
                  const externalTarget = sanitizeExternalUrl(stream.externalUrl ?? stream.magnetUri ?? stream.url);
                  const kindColor =
                    stream.kind === 'HLS'
                      ? 'var(--cs-emerald)'
                      : stream.kind === 'MP4'
                      ? 'var(--cs-sky)'
                      : stream.kind === 'TORRENT'
                      ? 'var(--cs-amber)'
                      : 'var(--cs-text-muted)';

                  return (
                    <div
                      key={stream.id}
                      className="cs-card"
                      style={{ display: 'flex', flexDirection: 'column', gap: 10 }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: 6 }}>
                        <span
                          className="cs-badge"
                          style={{ background: 'var(--cs-primary-soft)', color: 'var(--cs-primary)', border: '1px solid var(--cs-primary)' }}
                        >
                          [{stream.addonName}]
                        </span>
                        <span
                          className="cs-badge"
                          style={{ background: 'var(--cs-card)', border: `1px solid ${kindColor}`, color: kindColor }}
                        >
                          {stream.kind === 'TORRENT' ? 'P2P / MAGNET' : stream.kind}
                        </span>
                        {stream.isDirectPlayable && (
                          <span className="cs-badge" style={{ background: 'rgba(16,185,129,0.16)', color: 'var(--cs-emerald)' }}>
                            Player iOS Nativo
                          </span>
                        )}
                      </div>

                      <div>
                        <div style={{ fontWeight: 700, fontSize: 14 }}>{stream.name}</div>
                        {stream.title && stream.title !== stream.name && (
                          <div style={{ fontSize: 12.5, color: 'var(--cs-text-muted)', marginTop: 3, whiteSpace: 'pre-line' }}>
                            {stream.title}
                          </div>
                        )}
                      </div>

                      {stream.isP2pPlayable && (
                        <div style={{ fontSize: 11.5, color: 'var(--cs-amber)', lineHeight: 1.4 }}>
                          Limitação do iOS: a Apple bloqueia motores BitTorrent/P2P embutidos no WebView. Use um player externo compatível (Infuse, Outplayer ou VLC) ou escolha uma fonte HTTP/HLS direta acima.
                        </div>
                      )}

                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                        {stream.isDirectPlayable && stream.url && (
                          <>
                            <button
                              type="button"
                              className="cs-btn-primary"
                              style={{ flex: '1 1 160px' }}
                              onClick={() => onPlayStream(stream, selectedSubtitle)}
                            >
                              <Play size={16} fill="currentColor" /> {strings.streamPlay}
                            </button>
                            {stream.kind !== 'HLS' && (
                              <button
                                type="button"
                                className="cs-btn-outline"
                                onClick={() => onDownloadStream(stream)}
                              >
                                <Download size={16} /> {strings.downloadOffline}
                              </button>
                            )}
                            <a
                              href={buildExternalPlayerUrl('outplayer', stream.url)}
                              className="cs-btn-outline"
                              style={{ textDecoration: 'none' }}
                            >
                              <ExternalLink size={15} /> Outplayer
                            </a>
                            <a
                              href={buildExternalPlayerUrl('vlc', stream.url)}
                              className="cs-btn-outline"
                              style={{ textDecoration: 'none' }}
                            >
                              <ExternalLink size={15} /> VLC
                            </a>
                          </>
                        )}

                        {!stream.isDirectPlayable && externalTarget && (
                          <>
                            <a
                              href={externalTarget}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="cs-btn-primary"
                              style={{ textDecoration: 'none', flex: '1 1 160px' }}
                            >
                              <ExternalLink size={16} /> {stream.isP2pPlayable ? 'Abrir Magnet Externo' : strings.streamOpenExternal}
                            </a>
                            {stream.url && (
                              <a
                                href={buildExternalPlayerUrl('infuse', stream.url)}
                                className="cs-btn-outline"
                                style={{ textDecoration: 'none' }}
                              >
                                <Link2 size={15} /> Infuse
                              </a>
                            )}
                          </>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
};
