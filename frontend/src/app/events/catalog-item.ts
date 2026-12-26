export type CatalogItemKind = 'MOVIE' | 'SERIES' | 'GAME';

export interface CatalogItem {
  kind: CatalogItemKind;
  externalId: number;
  title: string;
  releaseYear: number | null;
  overview: string | null;
  overviewInEnglish: boolean;
  imageUrl: string | null;
}
