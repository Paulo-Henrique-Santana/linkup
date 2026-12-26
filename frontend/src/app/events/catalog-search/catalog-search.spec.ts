import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CatalogGameDetails, CatalogWatchDetails } from '../catalog-details';
import { CatalogItem } from '../catalog-item';
import { EventType } from '../event-type';
import { CatalogSearch } from './catalog-search';

const matrix: CatalogItem = {
  kind: 'MOVIE',
  externalId: 603,
  title: 'Matrix',
  releaseYear: 1999,
  overview: 'Um hacker descobre a verdade.',
  overviewInEnglish: false,
  imageUrl: 'https://image.tmdb.org/t/p/w185/matrix.jpg',
};

const tacoma: CatalogItem = {
  kind: 'SERIES',
  externalId: 86831,
  title: 'Tacoma FD',
  releaseYear: 2019,
  overview: 'A firehouse in a rainy city.',
  overviewInEnglish: true,
  imageUrl: null,
};

const matrixDetails: CatalogWatchDetails = {
  rating: 8.3,
  ratingCount: 29604,
  genres: ['Ação'],
  runtimeMinutes: 136,
  seasonCount: null,
  episodeCount: null,
  seriesStatus: null,
  trailerUrl: null,
};

const zelda: CatalogItem = {
  kind: 'GAME',
  externalId: 7346,
  title: 'Zelda',
  releaseYear: 2017,
  overview: null,
  overviewInEnglish: false,
  imageUrl: null,
};

const valorant: CatalogItem = {
  kind: 'GAME',
  externalId: 126459,
  title: 'Valorant',
  releaseYear: 2020,
  overview: 'A tactical shooter.',
  overviewInEnglish: true,
  imageUrl: null,
};

const zeldaDetails: CatalogGameDetails = {
  rating: 9.7,
  ratingCount: 3500,
  genres: ['Aventura'],
  themes: ['Fantasia'],
  gameModes: ['Um jogador'],
  maxOnlinePlayers: null,
  portugueseSupport: [],
  trailerUrl: null,
  storeLinks: [],
};

const unknownSeries: CatalogItem = {
  kind: 'SERIES',
  externalId: 603,
  title: 'Matrix: a série',
  releaseYear: null,
  overview: null,
  overviewInEnglish: false,
  imageUrl: null,
};

describe('CatalogSearch', () => {
  let fixture: ComponentFixture<CatalogSearch>;
  let http: HttpTestingController;
  let overviewHeight: number;
  let notifyResize: () => void;

  const element = () => fixture.nativeElement as HTMLElement;
  const field = () => element().querySelector<HTMLInputElement>('input[role=combobox]');
  const options = () =>
    Array.from(element().querySelectorAll<HTMLElement>('li.p-autocomplete-option'));
  const emptyMessage = () =>
    element().querySelector('.p-autocomplete-empty-message')?.textContent?.trim();
  const settle = () => vi.advanceTimersByTimeAsync(600);

  const button = (label: string) =>
    Array.from(element().querySelectorAll('button')).find(
      (candidate) => candidate.textContent?.trim() === label,
    );
  const overview = () => element().querySelector<HTMLElement>('#catalog-overview')!;

  const status = () => element().querySelector('[role=status]')?.textContent?.trim();
  const statuses = () =>
    Array.from(element().querySelectorAll('[role=status]')).map((region) =>
      region.textContent?.trim(),
    );

  const press = async (key: string) => {
    field()!.dispatchEvent(new KeyboardEvent('keydown', { key, code: key, bubbles: true }));
    await settle();
  };

  const createSearch = async (type: EventType) => {
    fixture?.destroy();
    fixture = TestBed.createComponent(CatalogSearch);
    fixture.componentRef.setInput('type', type);
    document.body.append(element());
    await settle();
  };

  const typeQuery = async (value: string) => {
    field()!.value = value;
    field()!.dispatchEvent(new Event('input', { bubbles: true }));
    await settle();
  };

  const respond = async (url: string, items: CatalogItem[]) => {
    http.expectOne(url).flush(items);
    await settle();
  };

  const respondDetails = async () => {
    http.expectOne('/api/catalog/MOVIE/603').flush(matrixDetails);
    await settle();
  };

  const selectMatrix = async () => {
    await typeQuery('matrix');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix]);
    options()[0].click();
    await settle();
    await respondDetails();
  };

  const selectValorant = async () => {
    await createSearch('PLAY');
    await typeQuery('valorant');
    await respond('/api/catalog?type=PLAY&query=valorant', [valorant]);
    options()[0].click();
    await settle();
    http.expectOne('/api/catalog/GAME/126459').flush(zeldaDetails);
    await settle();
    return http.expectOne('/api/catalog/GAME/126459/translated-overview');
  };

  beforeEach(async () => {
    vi.useFakeTimers();
    overviewHeight = 60;
    vi.stubGlobal(
      'ResizeObserver',
      class {
        constructor(callback: () => void) {
          notifyResize = callback;
        }
        observe = () => notifyResize();
        unobserve = () => undefined;
        disconnect = () => (notifyResize = () => undefined);
      },
    );
    vi.spyOn(Element.prototype, 'clientHeight', 'get').mockReturnValue(60);
    vi.spyOn(Element.prototype, 'scrollHeight', 'get').mockImplementation(() => overviewHeight);
    Element.prototype.scrollIntoView ??= () => undefined;
    TestBed.configureTestingModule({
      imports: [CatalogSearch],
      providers: [provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    await createSearch('WATCH');
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
    vi.useRealTimers();
  });

  it('should list the results with kind and year', async () => {
    await typeQuery('  matrix ');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix, unknownSeries]);

    expect(
      options().map((option) =>
        Array.from(option.querySelectorAll('p')).map((line) => line.textContent),
      ),
    ).toEqual([
      ['Matrix', 'Filme · 1999'],
      ['Matrix: a série', 'Série'],
    ]);
    expect(options().map((option) => option.getAttribute('aria-label'))).toEqual([
      'Matrix, Filme · 1999',
      'Matrix: a série, Série',
    ]);
    expect(status()).toBe('2 resultados');
    expect(options()[0].querySelector('img')?.getAttribute('src')).toBe(matrix.imageUrl);
    expect(options()[1].querySelector('img')).toBeNull();
  });

  it('should not search with a single character', async () => {
    await typeQuery('m');
    http.expectNone(() => true);
  });

  it('should tell when it is searching and when nothing is found', async () => {
    await typeQuery('xyz');
    expect(emptyMessage()).toBe('Buscando...');
    expect(status()).toBe('Buscando...');

    await respond('/api/catalog?type=WATCH&query=xyz', []);
    expect(emptyMessage()).toBe('Nenhum resultado encontrado');
    expect(status()).toBe('Nenhum resultado encontrado');
  });

  it('should report a failure and allow repeating the same search', async () => {
    await typeQuery('matrix');
    http
      .expectOne('/api/catalog?type=WATCH&query=matrix')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await settle();
    expect(emptyMessage()).toBe('Não foi possível buscar agora. Tente de novo em instantes.');

    await press('Enter');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix]);
    expect(options()).toHaveLength(1);
  });

  it('should keep the list open when Enter is pressed before the results arrive', async () => {
    await typeQuery('matrix');
    await press('Enter');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix]);
    expect(options()).toHaveLength(1);
  });

  it('should reopen a closed list with the arrow down key', async () => {
    await typeQuery('matrix');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix]);
    await press('Escape');
    expect(options()).toHaveLength(0);

    await press('ArrowDown');
    expect(options()).toHaveLength(1);
  });

  it('should select the highlighted result with Enter', async () => {
    await typeQuery('matrix');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix]);
    await press('ArrowDown');
    await press('Enter');
    await respondDetails();
    expect(fixture.componentInstance.selected()).toEqual(matrix);
  });

  it('should show the selected item instead of the field', async () => {
    await selectMatrix();

    expect(fixture.componentInstance.selected()).toEqual(matrix);
    expect(field()).toBeNull();
    expect(document.activeElement?.textContent?.trim()).toBe('Trocar');
    expect(element().textContent).toContain('Matrix');
    expect(element().textContent).toContain('Filme · 1999');
    expect(element().textContent).toContain('2h 16min');
    expect(element().textContent).toContain('Um hacker descobre a verdade.');
  });

  it('should clear the selection and the field when changing the item', async () => {
    await selectMatrix();
    button('Trocar')!.click();
    await settle();

    expect(fixture.componentInstance.selected()).toBeNull();
    expect(field()!.value).toBe('');
    expect(options()).toHaveLength(0);
    expect(document.activeElement).toBe(field());
  });

  it('should expand and collapse a truncated overview', async () => {
    overviewHeight = 140;
    await selectMatrix();
    expect(document.activeElement).toBe(button('Trocar'));
    expect(overview().classList).toContain('line-clamp-3');
    expect(button('Ver mais')!.getAttribute('aria-expanded')).toBe('false');

    button('Ver mais')!.click();
    await settle();
    expect(overview().classList).not.toContain('line-clamp-3');
    expect(button('Ver mais')).toBeUndefined();
    expect(button('Ver menos')!.getAttribute('aria-expanded')).toBe('true');

    button('Ver menos')!.click();
    await settle();
    expect(overview().classList).toContain('line-clamp-3');
    expect(button('Ver mais')).toBeDefined();
  });

  it('should offer to expand the overview only while it does not fit', async () => {
    await selectMatrix();
    expect(button('Ver mais')).toBeUndefined();

    overviewHeight = 140;
    notifyResize();
    await settle();
    expect(button('Ver mais')).toBeDefined();

    overviewHeight = 60;
    notifyResize();
    await settle();
    expect(button('Ver mais')).toBeUndefined();
  });

  it('should show the overview collapsed after selecting an item again', async () => {
    overviewHeight = 140;
    await selectMatrix();
    button('Ver mais')!.click();
    await settle();
    button('Trocar')!.click();
    await settle();

    await selectMatrix();
    expect(overview().classList).toContain('line-clamp-3');
    expect(button('Ver mais')).toBeDefined();
  });

  it('should search games when the type is play', async () => {
    await createSearch('PLAY');
    await typeQuery('zelda');
    await respond('/api/catalog?type=PLAY&query=zelda', [zelda]);
    options()[0].click();
    await settle();
    http.expectOne('/api/catalog/GAME/7346').flush(zeldaDetails);
    await settle();
    expect(element().textContent).toContain('Jogo · 2017');
    expect(element().textContent).toContain('Um jogador');
  });

  it('should show the translated overview of a game', async () => {
    overviewHeight = 140;
    const translation = await selectValorant();
    expect(overview()).toBeNull();
    expect(element().querySelectorAll('p-skeleton')).toHaveLength(3);
    expect(element().textContent).not.toContain('A tactical shooter.');
    expect(statuses()).toEqual(['Detalhes carregados', 'Traduzindo a descrição...']);

    translation.flush({ overview: 'Um jogo de tiro tático.' });
    await settle();
    expect(element().querySelector('p-skeleton')).toBeNull();
    expect(overview().textContent?.trim()).toBe('Um jogo de tiro tático.');
    expect(overview().getAttribute('lang')).toBeNull();
    expect(button('Ver mais')).toBeDefined();
    expect(element().textContent).toContain('Traduzido automaticamente');
    expect(statuses()).toEqual(['Detalhes carregados', 'Descrição traduzida']);
  });

  it('should translate the overview of a series only available in English', async () => {
    await typeQuery('tacoma');
    await respond('/api/catalog?type=WATCH&query=tacoma', [tacoma]);
    options()[0].click();
    await settle();
    http.expectOne('/api/catalog/SERIES/86831').flush(matrixDetails);
    http
      .expectOne('/api/catalog/SERIES/86831/translated-overview')
      .flush({ overview: 'Um quartel de bombeiros em uma cidade chuvosa.' });
    await settle();

    expect(overview().textContent?.trim()).toBe('Um quartel de bombeiros em uma cidade chuvosa.');
    expect(element().textContent).toContain('Traduzido automaticamente');
  });

  it('should show the original overview when the translation fails', async () => {
    const translation = await selectValorant();
    translation.flush(null, { status: 503, statusText: 'Service Unavailable' });
    await settle();

    expect(overview().textContent?.trim()).toBe('A tactical shooter.');
    expect(overview().getAttribute('lang')).toBe('en');
    expect(element().textContent).not.toContain('Traduzido automaticamente');
    expect(statuses()).toEqual(['Detalhes carregados', 'Descrição disponível só em inglês']);
  });

  it('should credit the source of each type', async () => {
    const credits = () => element().querySelector('footer')!;
    expect(credits().querySelector('img')?.alt).toBe('TMDB');
    expect(credits().textContent).toContain(
      'not endorsed, certified, or otherwise approved by TMDB',
    );

    await createSearch('PLAY');
    expect(credits().querySelector('a')?.href).toBe('https://www.igdb.com/');
  });
});
