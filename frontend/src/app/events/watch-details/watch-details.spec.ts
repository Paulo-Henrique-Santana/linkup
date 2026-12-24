import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CatalogDetails } from '../catalog-details';
import { CatalogItem } from '../catalog-item';
import { WatchDetails } from './watch-details';

const matrix: CatalogItem = {
  kind: 'MOVIE',
  externalId: 603,
  title: 'Matrix',
  releaseYear: 1999,
  overview: null,
  imageUrl: null,
};

const breakingBad: CatalogItem = {
  ...matrix,
  kind: 'SERIES',
  externalId: 1396,
  title: 'Breaking Bad',
};

const noDetails: CatalogDetails = {
  rating: null,
  ratingCount: 0,
  genres: [],
  runtimeMinutes: null,
  seasonCount: null,
  episodeCount: null,
  seriesStatus: null,
  trailerUrl: null,
};

describe('WatchDetails', () => {
  let fixture: ComponentFixture<WatchDetails>;
  let http: HttpTestingController;

  const element = () => fixture.nativeElement as HTMLElement;
  const text = () => element().textContent?.replace(/\s+/g, ' ').trim();
  const status = () => element().querySelector('[role=status]')?.textContent;
  const lines = () =>
    Array.from(element().querySelectorAll('p')).map((line) =>
      line.textContent?.replace(/\s+/g, ' ').trim(),
    );
  const genres = () =>
    Array.from(element().querySelectorAll('li')).map((genre) => genre.textContent?.trim());
  const trailer = () => element().querySelector('a');

  const show = (item: CatalogItem) => {
    fixture.componentRef.setInput('item', item);
    TestBed.tick();
  };

  const respond = async (url: string, details: Partial<CatalogDetails>) => {
    http.expectOne(url).flush({ ...noDetails, ...details });
    await fixture.whenStable();
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [WatchDetails],
      providers: [provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(WatchDetails);
    document.body.append(element());
  });

  afterEach(() => http.verify());

  it('should show the details of a movie', async () => {
    show(matrix);
    expect(status()).toBe('Carregando detalhes...');

    await respond('/api/catalog/MOVIE/603', {
      rating: 8.268,
      ratingCount: 29604,
      genres: ['Ação', 'Ficção científica'],
      runtimeMinutes: 136,
      trailerUrl: 'https://www.youtube.com/watch?v=matrix',
    });

    expect(status()).toBe('Detalhes carregados');
    expect(lines()).toEqual(['2h 16min', 'Nota 8,3/10 (29.604 votos)']);
    expect(genres()).toEqual(['Ação', 'Ficção científica']);
    expect(trailer()?.textContent?.trim()).toBe('Ver trailer');
    expect(trailer()?.href).toBe('https://www.youtube.com/watch?v=matrix');
    expect(trailer()?.target).toBe('_blank');
  });

  it('should show the seasons, episodes and status of a series', async () => {
    show(breakingBad);
    await respond('/api/catalog/SERIES/1396', {
      seasonCount: 5,
      episodeCount: 62,
      seriesStatus: 'ENDED',
    });
    expect(lines()).toEqual(['5 temporadas · 62 episódios · Finalizada']);
  });

  it('should use the singular for a single season, episode and vote', async () => {
    show(breakingBad);
    await respond('/api/catalog/SERIES/1396', {
      rating: 9,
      ratingCount: 1,
      seasonCount: 1,
      episodeCount: 1,
      seriesStatus: 'AIRING',
    });
    expect(lines()).toEqual(['1 temporada · 1 episódio · Em exibição', 'Nota 9,0/10 (1 voto)']);
  });

  it.each([
    [45, '45min'],
    [60, '1h'],
    [125, '2h 5min'],
  ])('should show a duration of %i minutes as %s', async (runtimeMinutes, duration) => {
    show(matrix);
    await respond('/api/catalog/MOVIE/603', { runtimeMinutes });
    expect(lines()).toEqual([duration]);
  });

  it('should leave out what is unknown', async () => {
    show(matrix);
    await respond('/api/catalog/MOVIE/603', {});
    expect(text()).toBe('Detalhes carregados');
    expect(trailer()).toBeNull();
  });

  it('should report a failure and allow trying again', async () => {
    show(matrix);
    http
      .expectOne('/api/catalog/MOVIE/603')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();
    expect(element().querySelector('[role=alert]')?.textContent).toContain(
      'Não foi possível carregar a nota, os gêneros e o trailer.',
    );

    expect(status()).toBe('');

    element().querySelector('button')!.click();
    TestBed.tick();
    expect(text()).toBe('Carregando detalhes...');
    expect(document.activeElement).toBe(element());
    await respond('/api/catalog/MOVIE/603', { runtimeMinutes: 136 });
    expect(lines()).toEqual(['2h 16min']);
  });
});
