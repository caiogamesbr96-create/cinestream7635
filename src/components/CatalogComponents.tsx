import React, { useEffect, useState } from 'react';
import { Film, Play, Star, X, SlidersHorizontal, Sparkles, Info, ChevronRight, RefreshCw } from 'lucide-react';
import {
  AdvancedFilterState,
  CatalogSection,
  ContinueWatchingEntry,
  FavoriteItem,
  GenreOption,
  MetaItem,
  SortOption,
  TypeFilterOption,
  YearFilterOption,
  countActiveFilters,
  formatDuration,
} from '../types/models';
import { AppStrings } from '../i18n/strings';

interface RotatingHeroBannerProps {
  items: MetaItem[];
  strings: AppStrings;
  onSelect: (item: MetaItem) => void;
  onSurpriseMe: () => void;
}

export const RotatingHeroBanner: React.FC<RotatingHeroBannerProps> = ({
  items,
  strings,
  onSelect,
  onSurpriseMe,
}) => {
  const pool = items.slice(0, 6);
  const [index, setIndex] = useState(0);

  useEffect(() => {
    if (pool.length <= 1) return;
    const id = window.setInterval(() => setIndex((prev) => (prev + 1) % pool.length), 6500);
    return () => window.clearInterval(id);
  }, [pool.length]);

  const active = pool[index % Math.max(pool.length, 1)];
  if (!active) return null;

  const imageUrl = active.background || active.poster;

  return (
    <div className="cs-hero">
      {imageUrl && (
        <img
          src={imageUrl}
          alt={active.name}
          className="cs-hero-img"
          loading="eager"
          onError={(e) => {
            (e.currentTarget as HTMLImageElement).style.display = 'none';
          }}
        />
      )}
      <div className="cs-hero-scrim" />
      <div className="cs-hero-content">
        <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 8 }}>
          <span
            className="cs-badge"
            style={{ background: 'var(--cs-primary)', color: 'var(--cs-on-primary)' }}
          >
            {strings.featuredBadge}
          </span>
          {active.imdbRating && (
            <span className="cs-rating-pill">
              <Star size={11} fill="currentColor" /> {active.imdbRating}
            </span>
          )}
          {active.releaseInfo && (
            <span style={{ fontSize: 12, color: 'rgba(255,255,255,0.8)', fontWeight: 600 }}>
              {active.releaseInfo}
            </span>
          )}
        </div>

        <h2
          className="font-display"
          style={{
            fontSize: 'clamp(22px, 4.5vw, 34px)',
            fontWeight: 800,
            color: '#fff',
            lineHeight: 1.12,
            textShadow: '0 2px 14px rgba(0,0,0,0.65)',
          }}
        >
          {active.name}
        </h2>

        {active.description && (
          <p
            style={{
              margin: 0,
              fontSize: 13,
              color: 'rgba(255,255,255,0.82)',
              maxWidth: 620,
              display: '-webkit-box',
              WebkitLineClamp: 2,
              WebkitBoxOrient: 'vertical',
              overflow: 'hidden',
            }}
          >
            {active.description}
          </p>
        )}

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, marginTop: 4 }}>
          <button type="button" className="cs-btn-primary" onClick={() => onSelect(active)}>
            <Play size={16} fill="currentColor" /> {strings.watchNow}
          </button>
          <button
            type="button"
            className="cs-btn-outline"
            style={{ background: 'rgba(16,18,25,0.72)', borderColor: 'rgba(255,255,255,0.28)', color: '#fff' }}
            onClick={() => onSelect(active)}
          >
            <Info size={16} /> {strings.detailsLabel}
          </button>
          <button
            type="button"
            className="cs-btn-outline"
            style={{ background: 'rgba(16,18,25,0.72)', borderColor: 'rgba(255,255,255,0.22)', color: '#fff' }}
            onClick={onSurpriseMe}
          >
            <Sparkles size={15} /> {strings.surpriseMe}
          </button>
        </div>

        {pool.length > 1 && (
          <div style={{ display: 'flex', gap: 6, marginTop: 4 }}>
            {pool.map((item, idx) => (
              <button
                key={item.id}
                type="button"
                aria-label={`Destaque ${idx + 1}`}
                onClick={() => setIndex(idx)}
                style={{
                  minHeight: 16,
                  padding: '6px 0',
                  background: 'transparent',
                  border: 0,
                  display: 'flex',
                  alignItems: 'center',
                }}
              >
                <span
                  style={{
                    display: 'block',
                    height: 4,
                    width: idx === index ? 24 : 8,
                    borderRadius: 99,
                    background: idx === index ? 'var(--cs-primary)' : 'rgba(255,255,255,0.35)',
                    transition: 'width 0.2s ease',
                  }}
                />
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

interface MediaPosterCardProps {
  item: MetaItem;
  onClick: (item: MetaItem) => void;
}

export const MediaPosterCard: React.FC<MediaPosterCardProps> = ({ item, onClick }) => {
  const [imgFailed, setImgFailed] = useState(false);

  return (
    <button type="button" className="cs-poster-card" onClick={() => onClick(item)}>
      <div className="cs-poster-frame">
        {item.poster && !imgFailed ? (
          <img
            src={item.poster}
            alt={item.name}
            loading="lazy"
            onError={() => setImgFailed(true)}
          />
        ) : (
          <div
            style={{
              width: '100%',
              height: '100%',
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 6,
              padding: 8,
              color: 'var(--cs-text-muted)',
              textAlign: 'center',
            }}
          >
            <Film size={28} />
            <span style={{ fontSize: 11 }}>{item.name}</span>
          </div>
        )}

        {item.imdbRating && (
          <span
            className="cs-rating-pill"
            style={{
              position: 'absolute',
              top: 6,
              right: 6,
              background: 'rgba(9,9,13,0.82)',
              fontSize: 10,
              padding: '2px 6px',
            }}
          >
            <Star size={9} fill="currentColor" /> {item.imdbRating}
          </span>
        )}
      </div>
      <span className="cs-poster-title">{item.name}</span>
      {item.releaseInfo && (
        <span style={{ fontSize: 11, color: 'var(--cs-text-muted)' }}>{item.releaseInfo}</span>
      )}
    </button>
  );
};

interface ContinueWatchingRowProps {
  entries: ContinueWatchingEntry[];
  title: string;
  onResume: (entry: ContinueWatchingEntry) => void;
  onRemove: (key: string) => void;
}

export const ContinueWatchingRow: React.FC<ContinueWatchingRowProps> = ({
  entries,
  title,
  onResume,
  onRemove,
}) => {
  if (entries.length === 0) return null;

  return (
    <section className="cs-section">
      <div className="cs-section-header">
        <h3 className="cs-section-title">{title}</h3>
      </div>
      <div className="cs-carousel">
        {entries.map((entry) => {
          const pct =
            entry.durationMs > 0
              ? Math.max(2, Math.min(100, (entry.positionMs / entry.durationMs) * 100))
              : 0;
          return (
            <div
              key={entry.key}
              style={{
                flex: '0 0 218px',
                scrollSnapAlign: 'start',
                background: 'var(--cs-surface-variant)',
                border: '1px solid var(--cs-border)',
                borderRadius: 14,
                overflow: 'hidden',
                position: 'relative',
              }}
            >
              <button
                type="button"
                onClick={() => onResume(entry)}
                style={{
                  display: 'block',
                  width: '100%',
                  background: 'none',
                  border: 0,
                  padding: 0,
                  textAlign: 'left',
                }}
              >
                <div style={{ position: 'relative', aspectRatio: '16 / 9', background: 'var(--cs-card)' }}>
                  {(entry.background || entry.poster) && (
                    <img
                      src={entry.background || entry.poster}
                      alt={entry.title}
                      loading="lazy"
                      style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                    />
                  )}
                  <div
                    style={{
                      position: 'absolute',
                      inset: 0,
                      background: 'linear-gradient(180deg, transparent 40%, rgba(0,0,0,0.78) 100%)',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                    }}
                  >
                    <span
                      style={{
                        width: 40,
                        height: 40,
                        borderRadius: 999,
                        background: 'rgba(229,9,20,0.9)',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        color: '#fff',
                      }}
                    >
                      <Play size={18} fill="currentColor" />
                    </span>
                  </div>
                  <div
                    style={{
                      position: 'absolute',
                      left: 0,
                      right: 0,
                      bottom: 0,
                      height: 4,
                      background: 'rgba(255,255,255,0.2)',
                    }}
                  >
                    <div style={{ height: '100%', width: `${pct}%`, background: 'var(--cs-primary)' }} />
                  </div>
                </div>
                <div style={{ padding: '8px 10px' }}>
                  <div style={{ fontSize: 13, fontWeight: 700, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                    {entry.title}
                  </div>
                  <div style={{ fontSize: 11, color: 'var(--cs-text-muted)', marginTop: 2 }}>
                    {entry.season != null && entry.episode != null
                      ? `T${entry.season}:E${entry.episode} • `
                      : ''}
                    {formatDuration(entry.positionMs)}
                    {entry.durationMs > 0 ? ` / ${formatDuration(entry.durationMs)}` : ''}
                  </div>
                </div>
              </button>
              <button
                type="button"
                aria-label="Remover do histórico"
                onClick={() => onRemove(entry.key)}
                style={{
                  position: 'absolute',
                  top: 4,
                  right: 4,
                  width: 34,
                  height: 34,
                  minHeight: 34,
                  borderRadius: 999,
                  background: 'rgba(9,9,13,0.78)',
                  border: '1px solid rgba(255,255,255,0.2)',
                  color: '#fff',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <X size={14} />
              </button>
            </div>
          );
        })}
      </div>
    </section>
  );
};

interface FavoritesRowProps {
  favorites: FavoriteItem[];
  title: string;
  onSelect: (item: MetaItem) => void;
}

export const FavoritesRow: React.FC<FavoritesRowProps> = ({ favorites, title, onSelect }) => {
  if (favorites.length === 0) return null;
  return (
    <section className="cs-section">
      <div className="cs-section-header">
        <h3 className="cs-section-title">{title}</h3>
      </div>
      <div className="cs-carousel">
        {favorites.map((fav) => (
          <MediaPosterCard
            key={`${fav.type}:${fav.id}`}
            item={{
              id: fav.id,
              type: fav.type,
              name: fav.name,
              poster: fav.poster,
              background: fav.background,
              releaseInfo: fav.releaseInfo,
              imdbRating: fav.imdbRating,
              genres: [],
              cast: [],
              director: [],
              videos: [],
              trailers: [],
            }}
            onClick={onSelect}
          />
        ))}
      </div>
    </section>
  );
};

interface CatalogCarouselSectionProps {
  section: CatalogSection;
  strings: AppStrings;
  onSelectItem: (item: MetaItem) => void;
  onLoadMore: (sectionKey: string) => void;
  onRetry: (sectionKey: string) => void;
}

export const CatalogCarouselSection: React.FC<CatalogCarouselSectionProps> = ({
  section,
  strings,
  onSelectItem,
  onLoadMore,
  onRetry,
}) => {
  return (
    <section className="cs-section">
      <div className="cs-section-header">
        <div style={{ minWidth: 0 }}>
          <h3 className="cs-section-title" style={{ whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
            {section.displayTitle}
          </h3>
          <span style={{ fontSize: 11, color: 'var(--cs-text-muted)' }}>{section.addonName}</span>
        </div>
        {section.hasMore && !section.isLoading && section.items.length > 0 && (
          <button
            type="button"
            className="cs-pill"
            disabled={section.isLoadingMore}
            onClick={() => onLoadMore(section.key)}
          >
            {section.isLoadingMore ? strings.loadingMore : strings.loadMore}
            <ChevronRight size={14} />
          </button>
        )}
      </div>

      {section.isLoading && section.items.length === 0 ? (
        <div style={{ padding: '20px 16px', display: 'flex', alignItems: 'center', gap: 10, color: 'var(--cs-text-muted)', fontSize: 13 }}>
          <span className="cs-spinner" style={{ width: 20, height: 20, borderWidth: 2 }} />
          <span>Carregando catálogo...</span>
        </div>
      ) : section.errorMessage && section.items.length === 0 ? (
        <div style={{ padding: '0 16px' }}>
          <div className="cs-card" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
            <span style={{ fontSize: 12.5, color: 'var(--cs-text-muted)' }}>{section.errorMessage}</span>
            <button type="button" className="cs-pill" onClick={() => onRetry(section.key)}>
              <RefreshCw size={13} /> {strings.retry}
            </button>
          </div>
        </div>
      ) : section.items.length === 0 ? null : (
        <div className="cs-carousel">
          {section.items.map((item) => (
            <MediaPosterCard key={`${section.key}_${item.type}_${item.id}`} item={item} onClick={onSelectItem} />
          ))}
        </div>
      )}
    </section>
  );
};

interface AdvancedFilterBarProps {
  filters: AdvancedFilterState;
  strings: AppStrings;
  onChange: (next: AdvancedFilterState) => void;
  onClear: () => void;
}

export const AdvancedFilterBar: React.FC<AdvancedFilterBarProps> = ({
  filters,
  strings,
  onChange,
  onClear,
}) => {
  const [open, setOpen] = useState(false);
  const activeCount = countActiveFilters(filters);

  return (
    <div style={{ padding: '0 calc(16px + var(--safe-right)) 8px calc(16px + var(--safe-left))' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
        <button
          type="button"
          className={`cs-pill ${activeCount > 0 ? 'active' : ''}`}
          onClick={() => setOpen((v) => !v)}
        >
          <SlidersHorizontal size={14} />
          <span>
            {strings.filtersToggle}
            {activeCount > 0 ? ` (${activeCount})` : ''}
          </span>
        </button>
        {activeCount > 0 && (
          <button type="button" className="cs-pill" onClick={onClear}>
            <X size={13} /> {strings.filtersClear}
          </button>
        )}
      </div>

      {open && (
        <div
          className="cs-card"
          style={{ marginTop: 10, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(145px, 1fr))', gap: 10 }}
        >
          <label style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12 }}>
            <span style={{ color: 'var(--cs-text-muted)' }}>Tipo</span>
            <select
              className="cs-input"
              style={{ minHeight: 42, padding: '6px 10px', fontSize: 13 }}
              value={filters.typeFilter}
              onChange={(e) => onChange({ ...filters, typeFilter: e.target.value as TypeFilterOption })}
            >
              <option value="ALL">Todos</option>
              <option value="MOVIE">{strings.filterMovieLabel}</option>
              <option value="SERIES">{strings.filterSeriesLabel}</option>
              <option value="ANIME">{strings.filterAnimeLabel}</option>
            </select>
          </label>

          <label style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12 }}>
            <span style={{ color: 'var(--cs-text-muted)' }}>Gênero</span>
            <select
              className="cs-input"
              style={{ minHeight: 42, padding: '6px 10px', fontSize: 13 }}
              value={filters.genre}
              onChange={(e) => onChange({ ...filters, genre: e.target.value as GenreOption })}
            >
              <option value="ALL">Todos</option>
              <option value="ACTION">Ação / Aventura</option>
              <option value="COMEDY">Comédia</option>
              <option value="DRAMA">Drama</option>
              <option value="HORROR">Terror / Suspense</option>
              <option value="SCI_FI">Ficção Científica</option>
              <option value="ANIME">Anime / Animação</option>
              <option value="DOCUMENTARY">Documentário</option>
            </select>
          </label>

          <label style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12 }}>
            <span style={{ color: 'var(--cs-text-muted)' }}>Ano</span>
            <select
              className="cs-input"
              style={{ minHeight: 42, padding: '6px 10px', fontSize: 13 }}
              value={filters.year}
              onChange={(e) => onChange({ ...filters, year: e.target.value as YearFilterOption })}
            >
              <option value="ALL">Todos</option>
              <option value="Y2026">2026</option>
              <option value="Y2025">2025</option>
              <option value="Y2024">2024</option>
              <option value="Y2023">2023</option>
              <option value="D2020S">Anos 2020</option>
              <option value="D2010S">Anos 2010</option>
              <option value="D2000S">Anos 2000</option>
              <option value="CLASSIC">Clássicos (&lt;2000)</option>
            </select>
          </label>

          <label style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12 }}>
            <span style={{ color: 'var(--cs-text-muted)' }}>Ordenar</span>
            <select
              className="cs-input"
              style={{ minHeight: 42, padding: '6px 10px', fontSize: 13 }}
              value={filters.sortBy}
              onChange={(e) => onChange({ ...filters, sortBy: e.target.value as SortOption })}
            >
              <option value="DEFAULT">Padrão</option>
              <option value="NEWEST">Mais recentes</option>
              <option value="RATING">Maior nota IMDb</option>
              <option value="TITLE_ASC">A – Z</option>
            </select>
          </label>

          <div style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button
              type="button"
              className={`cs-pill amber ${filters.fanMadeOnly ? 'active' : ''}`}
              style={{ width: '100%', justifyContent: 'center', minHeight: 42 }}
              onClick={() => onChange({ ...filters, fanMadeOnly: !filters.fanMadeOnly })}
            >
              Feitos por Fãs
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
