import { EventType } from './event-type';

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

const KIND_LABELS: Record<CatalogItemKind, string> = {
  MOVIE: 'Filme',
  SERIES: 'Série',
  GAME: 'Jogo',
};

export function catalogItemKey({ kind, externalId }: CatalogItem): string {
  return `${kind}-${externalId}`;
}

export function describeCatalogItem({ kind, releaseYear }: CatalogItem): string {
  return releaseYear ? `${KIND_LABELS[kind]} · ${releaseYear}` : KIND_LABELS[kind];
}

export function eventTypeOf({ kind }: CatalogItem): EventType {
  return kind === 'GAME' ? 'PLAY' : 'WATCH';
}
