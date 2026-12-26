import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CatalogDetails, CatalogGameDetails, CatalogWatchDetails } from '../catalog-details';
import { CatalogItem } from '../catalog-item';
import { ItemDetails } from './item-details';

const matrix: CatalogItem = {
  kind: 'MOVIE',
  externalId: 603,
  title: 'Matrix',
  releaseYear: 1999,
  overview: null,
  overviewInEnglish: false,
  imageUrl: null,
};

const breakingBad: CatalogItem = {
  ...matrix,
  kind: 'SERIES',
  externalId: 1396,
  title: 'Breaking Bad',
};

const lethalCompany: CatalogItem = {
  ...matrix,
  kind: 'GAME',
  externalId: 212089,
  title: 'Lethal Company',
};

const noWatchDetails: CatalogWatchDetails = {
  rating: null,
  ratingCount: 0,
  genres: [],
  runtimeMinutes: null,
  seasonCount: null,
  episodeCount: null,
  seriesStatus: null,
  trailerUrl: null,
};

const noGameDetails: CatalogGameDetails = {
  rating: null,
  ratingCount: 0,
  genres: [],
  themes: [],
  gameModes: [],
  maxOnlinePlayers: null,
  portugueseSupport: [],
  trailerUrl: null,
  storeLinks: [],
};

describe('ItemDetails', () => {
  let fixture: ComponentFixture<ItemDetails>;
  let http: HttpTestingController;

  const element = () => fixture.nativeElement as HTMLElement;
  const text = () => element().textContent?.replace(/\s+/g, ' ').trim();
  const status = () => element().querySelector('[role=status]')?.textContent;
  const lines = () =>
    Array.from(element().querySelectorAll('p')).map((line) =>
      line.textContent?.replace(/\s+/g, ' ').trim(),
    );
  const tags = () =>
    Array.from(element().querySelectorAll('li')).map((tag) => tag.textContent?.trim());
  const ratingInfoButton = () =>
    element().querySelector<HTMLButtonElement>('[aria-label="Sobre a nota"]');
  const ratingInfo = () => {
    ratingInfoButton()?.focus();
    return document.querySelector('[role=tooltip]')?.textContent;
  };
  const links = () =>
    Array.from(element().querySelectorAll('a')).map((link) => [
      link.textContent?.trim(),
      link.href,
    ]);

  const show = (item: CatalogItem) => {
    fixture.componentRef.setInput('item', item);
    TestBed.tick();
  };

  const respond = async (url: string, details: CatalogDetails) => {
    http.expectOne(url).flush(details);
    await fixture.whenStable();
  };

  const respondMovie = (details: Partial<CatalogWatchDetails>) =>
    respond('/api/catalog/MOVIE/603', { ...noWatchDetails, ...details });

  const respondSeries = (details: Partial<CatalogWatchDetails>) =>
    respond('/api/catalog/SERIES/1396', { ...noWatchDetails, ...details });

  const respondGame = (details: Partial<CatalogGameDetails>) =>
    respond('/api/catalog/GAME/212089', { ...noGameDetails, ...details });

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ItemDetails],
      providers: [provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ItemDetails);
    document.body.append(element());
  });

  afterEach(() => http.verify());

  it('should show the details of a movie', async () => {
    show(matrix);
    expect(status()).toBe('Carregando detalhes...');

    await respondMovie({
      rating: 8.268,
      ratingCount: 29604,
      genres: ['Ação', 'Ficção científica'],
      runtimeMinutes: 136,
      trailerUrl: 'https://www.youtube.com/watch?v=matrix',
    });

    expect(status()).toBe('Detalhes carregados');
    expect(lines()).toEqual(['2h 16min', 'Nota 8,3/10']);
    expect(ratingInfo()).toBe('Nota da TMDB, com base em 29.604 votos de usuários');
    expect(tags()).toEqual(['Ação', 'Ficção científica']);
    expect(element().querySelector('ul')?.getAttribute('aria-label')).toBe('Gêneros');
    expect(links()).toEqual([['Ver trailer', 'https://www.youtube.com/watch?v=matrix']]);
    expect(element().querySelector('a')?.target).toBe('_blank');
  });

  it('should show the seasons, episodes and status of a series', async () => {
    show(breakingBad);
    await respondSeries({
      seasonCount: 5,
      episodeCount: 62,
      seriesStatus: 'ENDED',
    });
    expect(lines()).toEqual(['5 temporadas · 62 episódios · Finalizada']);
  });

  it('should use the singular for a single season, episode and vote', async () => {
    show(breakingBad);
    await respondSeries({
      rating: 9,
      ratingCount: 1,
      seasonCount: 1,
      episodeCount: 1,
      seriesStatus: 'AIRING',
    });
    expect(lines()).toEqual(['1 temporada · 1 episódio · Em exibição', 'Nota 9,0/10']);
    expect(ratingInfo()).toBe('Nota da TMDB, com base em 1 voto de usuário');
  });

  it.each([
    [45, '45min'],
    [60, '1h'],
    [125, '2h 5min'],
  ])('should show a duration of %i minutes as %s', async (runtimeMinutes, duration) => {
    show(matrix);
    await respondMovie({ runtimeMinutes });
    expect(lines()).toEqual([duration]);
  });

  it('should show the details of a game', async () => {
    show(lethalCompany);
    await respondGame({
      rating: 7.55,
      ratingCount: 1225,
      genres: ['Aventura', 'Indie'],
      themes: ['Terror', 'Indie'],
      gameModes: ['Um jogador', 'Cooperativo'],
      maxOnlinePlayers: 4,
      portugueseSupport: ['AUDIO', 'SUBTITLES', 'INTERFACE'],
      trailerUrl: 'https://www.youtube.com/watch?v=lethal',
      storeLinks: [{ store: 'STEAM', url: 'https://store.steampowered.com/app/1966720' }],
    });

    expect(lines()).toEqual([
      'Um jogador · Cooperativo · Até 4 jogadores online',
      'Nota 7,6/10',
      'Em português: áudio, legendas e interface',
    ]);
    expect(ratingInfo()).toBe(
      'Nota da IGDB, com base em 1.225 avaliações de usuários e da crítica externa',
    );
    expect(tags()).toEqual(['Aventura', 'Indie', 'Terror']);
    expect(element().querySelector('ul')?.getAttribute('aria-label')).toBe('Gêneros e temas');
    expect(links()).toEqual([
      ['Ver trailer', 'https://www.youtube.com/watch?v=lethal'],
      ['Steam', 'https://store.steampowered.com/app/1966720'],
    ]);
  });

  it('should link to each store of a game without a trailer', async () => {
    show(lethalCompany);
    await respondGame({
      storeLinks: [
        { store: 'EPIC_GAMES', url: 'https://store.epicgames.com/game' },
        { store: 'PLAYSTATION', url: 'https://store.playstation.com/game' },
      ],
    });
    expect(links()).toEqual([
      ['Epic Games', 'https://store.epicgames.com/game'],
      ['PlayStation', 'https://store.playstation.com/game'],
    ]);
  });

  it('should use the singular for a single rating of a game', async () => {
    show(lethalCompany);
    await respondGame({ rating: 8, ratingCount: 1 });
    expect(lines()).toEqual(['Nota 8,0/10']);
    expect(ratingInfo()).toBe(
      'Nota da IGDB, com base em 1 avaliação de usuário ou da crítica externa',
    );
  });

  it('should let Safari focus the rating info on tap, so that it stays open', async () => {
    show(matrix);
    await respondMovie({ rating: 8, ratingCount: 10 });
    expect(ratingInfoButton()?.getAttribute('tabindex')).toBe('0');
  });

  it('should leave out what is unknown', async () => {
    show(matrix);
    await respondMovie({});
    expect(text()).toBe('Detalhes carregados');

    show(lethalCompany);
    await respondGame({});
    expect(text()).toBe('Detalhes carregados');
    expect(links()).toEqual([]);
  });

  it('should report a failure and allow trying again', async () => {
    show(matrix);
    http
      .expectOne('/api/catalog/MOVIE/603')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();
    expect(element().querySelector('[role=alert]')?.textContent).toContain(
      'Não foi possível carregar os detalhes.',
    );

    expect(status()).toBe('');

    element().querySelector('button')!.click();
    TestBed.tick();
    expect(text()).toBe('Carregando detalhes...');
    expect(document.activeElement).toBe(element());
    await respondMovie({ runtimeMinutes: 136 });
    expect(lines()).toEqual(['2h 16min']);
  });
});
