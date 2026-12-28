import { AppLanguage } from '../types/models';

export interface AppStrings {
  appName: string;
  navHome: string;
  navMovies: string;
  navSeries: string;
  navAnimes: string;
  navFanMade: string;
  navDownloads: string;
  filterMovieLabel: string;
  filterSeriesLabel: string;
  filterAnimeLabel: string;
  myAddons: string;
  searchPlaceholder: string;
  searchSearching: string;
  searchNoResults: (q: string) => string;
  searchResultsTitle: (q: string) => string;
  featuredBadge: string;
  watchNow: string;
  detailsLabel: string;
  loadMore: string;
  loadingMore: string;
  retry: string;
  close: string;
  back: string;
  surpriseMe: string;
  filtersToggle: string;
  filtersClear: string;
  myListAdd: string;
  myListAdded: string;
  continueWatchingTitle: string;
  favoritesTitle: string;
  detailsSynopsis: string;
  detailsNoSynopsis: string;
  detailsCast: string;
  detailsDirector: string;
  detailsEpisodes: string;
  detailsSpecials: string;
  detailsSeason: (s: number) => string;
  streamsTitle: string;
  streamsLoading: string;
  streamsOptionsCount: (n: number) => string;
  streamsEmptyTitle: string;
  streamsEmptySubtitle: string;
  streamPlay: string;
  streamOpenExternal: string;
  subtitlesTitle: string;
  subtitlesNone: string;
  watchViewSources: string;
  backToEpisodes: string;
  backToDetails: string;
  downloadOffline: string;
  watchOffline: string;
  settingsTitle: string;
  settingsSubtitle: string;
  homeNoCatalogsTitle: string;
  homeNoCatalogsSubtitle: string;
  fanMadeBanner: string;
}

const PT_BR: AppStrings = {
  appName: 'CineStream',
  navHome: 'Início',
  navMovies: 'Filmes',
  navSeries: 'Séries',
  navAnimes: 'Animes',
  navFanMade: 'Feitos por Fãs',
  navDownloads: 'Downloads',
  filterMovieLabel: 'Filme',
  filterSeriesLabel: 'Série',
  filterAnimeLabel: 'Anime',
  myAddons: 'Addons',
  searchPlaceholder: 'Buscar filmes, séries, animes...',
  searchSearching: 'Pesquisando nos addons ativos...',
  searchNoResults: (q) => `Nenhum título encontrado para "${q}".`,
  searchResultsTitle: (q) => `Resultados para "${q}"`,
  featuredBadge: 'EM DESTAQUE',
  watchNow: 'Assistir',
  detailsLabel: 'Detalhes',
  loadMore: 'Carregar mais',
  loadingMore: 'Carregando...',
  retry: 'Tentar novamente',
  close: 'Fechar',
  back: 'Voltar',
  surpriseMe: 'Surpreenda-me',
  filtersToggle: 'Filtros',
  filtersClear: 'Limpar',
  myListAdd: '+ Minha Lista',
  myListAdded: 'Na Minha Lista ✓',
  continueWatchingTitle: 'Continuar Assistindo',
  favoritesTitle: 'Minha Lista',
  detailsSynopsis: 'Sinopse',
  detailsNoSynopsis: 'Sinopse não disponível para este título.',
  detailsCast: 'Elenco',
  detailsDirector: 'Direção',
  detailsEpisodes: 'Episódios',
  detailsSpecials: 'Especiais',
  detailsSeason: (s) => `Temporada ${s}`,
  streamsTitle: 'Fontes Disponíveis',
  streamsLoading: 'Consultando todos os addons de stream...',
  streamsOptionsCount: (n) => `${n} opções`,
  streamsEmptyTitle: 'Nenhuma fonte de vídeo encontrada',
  streamsEmptySubtitle:
    'Ative ou instale addons com recurso "stream" em Addons para assistir diretamente.',
  streamPlay: 'Reproduzir',
  streamOpenExternal: 'Abrir player externo',
  subtitlesTitle: 'Legendas',
  subtitlesNone: 'Sem legenda',
  watchViewSources: 'Assistir / Ver Fontes',
  backToEpisodes: 'Voltar aos Episódios',
  backToDetails: 'Voltar aos Detalhes',
  downloadOffline: 'Baixar Offline',
  watchOffline: 'Assistir Offline',
  settingsTitle: 'Configurações',
  settingsSubtitle: 'Personalize aparência, cores, idioma, rede e sincronização iOS',
  homeNoCatalogsTitle: 'Nenhum catálogo ativo',
  homeNoCatalogsSubtitle: 'Ative pelo menos um addon com catálogos para exibir filmes, séries e animes.',
  fanMadeBanner: 'Exibindo produções de fãs, fan edits e addons comunitários.',
};

const EN: AppStrings = {
  appName: 'CineStream',
  navHome: 'Home',
  navMovies: 'Movies',
  navSeries: 'Series',
  navAnimes: 'Anime',
  navFanMade: 'Fan Made',
  navDownloads: 'Downloads',
  filterMovieLabel: 'Movie',
  filterSeriesLabel: 'Series',
  filterAnimeLabel: 'Anime',
  myAddons: 'Addons',
  searchPlaceholder: 'Search movies, series, anime...',
  searchSearching: 'Searching active addons...',
  searchNoResults: (q) => `No titles found for "${q}".`,
  searchResultsTitle: (q) => `Results for "${q}"`,
  featuredBadge: 'FEATURED',
  watchNow: 'Watch',
  detailsLabel: 'Details',
  loadMore: 'Load more',
  loadingMore: 'Loading...',
  retry: 'Try again',
  close: 'Close',
  back: 'Back',
  surpriseMe: 'Surprise me',
  filtersToggle: 'Filters',
  filtersClear: 'Clear',
  myListAdd: '+ My List',
  myListAdded: 'In My List ✓',
  continueWatchingTitle: 'Continue Watching',
  favoritesTitle: 'My List',
  detailsSynopsis: 'Synopsis',
  detailsNoSynopsis: 'Synopsis unavailable for this title.',
  detailsCast: 'Cast',
  detailsDirector: 'Director',
  detailsEpisodes: 'Episodes',
  detailsSpecials: 'Specials',
  detailsSeason: (s) => `Season ${s}`,
  streamsTitle: 'Available Streams',
  streamsLoading: 'Querying all stream addons...',
  streamsOptionsCount: (n) => `${n} options`,
  streamsEmptyTitle: 'No streams found',
  streamsEmptySubtitle: 'Enable or install addons with the "stream" resource to watch directly.',
  streamPlay: 'Play',
  streamOpenExternal: 'Open external player',
  subtitlesTitle: 'Subtitles',
  subtitlesNone: 'Subtitles off',
  watchViewSources: 'Watch / View Sources',
  backToEpisodes: 'Back to Episodes',
  backToDetails: 'Back to Details',
  downloadOffline: 'Download Offline',
  watchOffline: 'Watch Offline',
  settingsTitle: 'Settings',
  settingsSubtitle: 'Customize appearance, colors, language, network and iOS sync',
  homeNoCatalogsTitle: 'No active catalogs',
  homeNoCatalogsSubtitle: 'Enable at least one catalog addon to browse movies, series and anime.',
  fanMadeBanner: 'Showing fan films, fan edits and community addons.',
};

const ES: AppStrings = {
  appName: 'CineStream',
  navHome: 'Inicio',
  navMovies: 'Películas',
  navSeries: 'Series',
  navAnimes: 'Animes',
  navFanMade: 'Hecho por Fans',
  navDownloads: 'Descargas',
  filterMovieLabel: 'Película',
  filterSeriesLabel: 'Serie',
  filterAnimeLabel: 'Anime',
  myAddons: 'Addons',
  searchPlaceholder: 'Buscar películas, series, animes...',
  searchSearching: 'Buscando en los addons activos...',
  searchNoResults: (q) => `No se encontraron títulos para "${q}".`,
  searchResultsTitle: (q) => `Resultados para "${q}"`,
  featuredBadge: 'DESTACADO',
  watchNow: 'Ver ahora',
  detailsLabel: 'Detalles',
  loadMore: 'Cargar más',
  loadingMore: 'Cargando...',
  retry: 'Reintentar',
  close: 'Cerrar',
  back: 'Volver',
  surpriseMe: 'Sorpréndeme',
  filtersToggle: 'Filtros',
  filtersClear: 'Limpiar',
  myListAdd: '+ Mi Lista',
  myListAdded: 'En Mi Lista ✓',
  continueWatchingTitle: 'Seguir Viendo',
  favoritesTitle: 'Mi Lista',
  detailsSynopsis: 'Sinopsis',
  detailsNoSynopsis: 'Sinopsis no disponible para este título.',
  detailsCast: 'Reparto',
  detailsDirector: 'Dirección',
  detailsEpisodes: 'Episodios',
  detailsSpecials: 'Especiales',
  detailsSeason: (s) => `Temporada ${s}`,
  streamsTitle: 'Fuentes Disponibles',
  streamsLoading: 'Consultando todos los addons de stream...',
  streamsOptionsCount: (n) => `${n} opciones`,
  streamsEmptyTitle: 'No se encontraron fuentes de video',
  streamsEmptySubtitle: 'Activa o instala addons con recurso "stream" para ver directamente.',
  streamPlay: 'Reproducir',
  streamOpenExternal: 'Abrir reproductor externo',
  subtitlesTitle: 'Subtítulos',
  subtitlesNone: 'Sin subtítulos',
  watchViewSources: 'Ver / Fuentes',
  backToEpisodes: 'Volver a Episodios',
  backToDetails: 'Volver a Detalles',
  downloadOffline: 'Descargar Offline',
  watchOffline: 'Ver Offline',
  settingsTitle: 'Ajustes',
  settingsSubtitle: 'Personaliza apariencia, colores, idioma, red y sincronización iOS',
  homeNoCatalogsTitle: 'Sin catálogos activos',
  homeNoCatalogsSubtitle: 'Activa al menos un addon de catálogo para ver películas, series y animes.',
  fanMadeBanner: 'Mostrando producciones de fans y addons comunitarios.',
};

export function getStrings(language: AppLanguage): AppStrings {
  if (language === 'en') return EN;
  if (language === 'es') return ES;
  return PT_BR;
}
