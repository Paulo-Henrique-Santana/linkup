export type CatalogSeriesStatus = 'PLANNED' | 'IN_PRODUCTION' | 'AIRING' | 'ENDED' | 'CANCELED';

export type CatalogLanguageSupport = 'AUDIO' | 'SUBTITLES' | 'INTERFACE';

export type CatalogStore =
  | 'STEAM'
  | 'EPIC_GAMES'
  | 'GOG'
  | 'XBOX'
  | 'PLAYSTATION'
  | 'NINTENDO'
  | 'GOOGLE_PLAY'
  | 'APP_STORE'
  | 'ITCH_IO'
  | 'META'
  | 'GAME_JOLT'
  | 'OFFICIAL_SITE';

export interface CatalogWatchDetails {
  rating: number | null;
  ratingCount: number;
  genres: string[];
  runtimeMinutes: number | null;
  seasonCount: number | null;
  episodeCount: number | null;
  seriesStatus: CatalogSeriesStatus | null;
  trailerUrl: string | null;
}

export interface CatalogGameDetails {
  rating: number | null;
  ratingCount: number;
  genres: string[];
  themes: string[];
  gameModes: string[];
  maxOnlinePlayers: number | null;
  portugueseSupport: CatalogLanguageSupport[];
  trailerUrl: string | null;
  storeLinks: { store: CatalogStore; url: string }[];
}

export type CatalogDetails = CatalogWatchDetails | CatalogGameDetails;
