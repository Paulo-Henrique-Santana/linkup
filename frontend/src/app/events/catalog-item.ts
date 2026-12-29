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

export function catalogItemKey({
  kind,
  externalId,
}: Pick<CatalogItem, 'kind' | 'externalId'>): string {
  return `${kind}-${externalId}`;
}

export function describeCatalogItem({
  kind,
  releaseYear,
}: Pick<CatalogItem, 'kind' | 'releaseYear'>): string {
  return releaseYear ? `${KIND_LABELS[kind]} · ${releaseYear}` : KIND_LABELS[kind];
}

export function eventTypeOf({ kind }: Pick<CatalogItem, 'kind'>): EventType {
  return kind === 'GAME' ? 'PLAY' : 'WATCH';
}
