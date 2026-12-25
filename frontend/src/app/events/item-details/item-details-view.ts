import {
  CatalogDetails,
  CatalogGameDetails,
  CatalogLanguageSupport,
  CatalogSeriesStatus,
  CatalogStore,
  CatalogWatchDetails,
} from '../catalog-details';

export interface ItemDetailsView {
  facts: string;
  rating: string | null;
  ratingInfo: string;
  tags: string[];
  tagsLabel: string;
  portuguese: string;
  trailerUrl: string | null;
  storeLinks: { label: string; url: string }[];
}

const STATUS_LABELS: Record<CatalogSeriesStatus, string> = {
  PLANNED: 'Planejada',
  IN_PRODUCTION: 'Em produção',
  AIRING: 'Em exibição',
  ENDED: 'Finalizada',
  CANCELED: 'Cancelada',
};

const LANGUAGE_SUPPORT_LABELS: Record<CatalogLanguageSupport, string> = {
  AUDIO: 'áudio',
  SUBTITLES: 'legendas',
  INTERFACE: 'interface',
};

const STORE_LABELS: Record<CatalogStore, string> = {
  STEAM: 'Steam',
  EPIC_GAMES: 'Epic Games',
  GOG: 'GOG',
  XBOX: 'Xbox',
  PLAYSTATION: 'PlayStation',
  NINTENDO: 'Nintendo',
  GOOGLE_PLAY: 'Google Play',
  APP_STORE: 'App Store',
  ITCH_IO: 'itch.io',
  META: 'Meta',
  GAME_JOLT: 'Game Jolt',
  OFFICIAL_SITE: 'Site oficial',
};

const RATING_FORMAT = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
});

const COUNT_FORMAT = new Intl.NumberFormat('pt-BR');

const LIST_FORMAT = new Intl.ListFormat('pt-BR');

export function toItemDetailsView(details: CatalogDetails): ItemDetailsView {
  return {
    rating: details.rating === null ? null : RATING_FORMAT.format(details.rating),
    trailerUrl: details.trailerUrl,
    ...('gameModes' in details ? gameView(details) : watchView(details)),
  };
}

function watchView(details: CatalogWatchDetails): Omit<ItemDetailsView, 'rating' | 'trailerUrl'> {
  return {
    facts: join([
      details.runtimeMinutes && duration(details.runtimeMinutes),
      details.seasonCount && count(details.seasonCount, 'temporada', 'temporadas'),
      details.episodeCount && count(details.episodeCount, 'episódio', 'episódios'),
      details.seriesStatus && STATUS_LABELS[details.seriesStatus],
    ]),
    ratingInfo: `Nota da TMDB, com base em ${count(details.ratingCount, 'voto de usuário', 'votos de usuários')}`,
    tags: details.genres,
    tagsLabel: 'Gêneros',
    portuguese: '',
    storeLinks: [],
  };
}

function gameView(details: CatalogGameDetails): Omit<ItemDetailsView, 'rating' | 'trailerUrl'> {
  return {
    facts: join([
      ...details.gameModes,
      details.maxOnlinePlayers &&
        `Até ${COUNT_FORMAT.format(details.maxOnlinePlayers)} jogadores online`,
    ]),
    ratingInfo: `Nota da IGDB, com base em ${count(
      details.ratingCount,
      'avaliação de usuário ou da crítica externa',
      'avaliações de usuários e da crítica externa',
    )}`,
    tags: [...new Set([...details.genres, ...details.themes])],
    tagsLabel: 'Gêneros e temas',
    portuguese: LIST_FORMAT.format(
      details.portugueseSupport.map((support) => LANGUAGE_SUPPORT_LABELS[support]),
    ),
    storeLinks: details.storeLinks.map(({ store, url }) => ({ label: STORE_LABELS[store], url })),
  };
}

function join(facts: (string | number | null)[]): string {
  return facts.filter(Boolean).join(' · ');
}

function count(value: number, singular: string, plural: string): string {
  return `${COUNT_FORMAT.format(value)} ${value === 1 ? singular : plural}`;
}

function duration(minutes: number): string {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return [hours && `${hours}h`, rest && `${rest}min`].filter(Boolean).join(' ');
}
