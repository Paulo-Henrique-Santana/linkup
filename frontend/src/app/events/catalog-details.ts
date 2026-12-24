export type CatalogSeriesStatus = 'PLANNED' | 'IN_PRODUCTION' | 'AIRING' | 'ENDED' | 'CANCELED';

export interface CatalogDetails {
  rating: number | null;
  ratingCount: number;
  genres: string[];
  runtimeMinutes: number | null;
  seasonCount: number | null;
  episodeCount: number | null;
  seriesStatus: CatalogSeriesStatus | null;
  trailerUrl: string | null;
}
