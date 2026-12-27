import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CatalogGameDetails, CatalogWatchDetails } from '../catalog-details';
import { CatalogItem } from '../catalog-item';
import { SuggestedItem } from './suggested-item';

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

const valorant: CatalogItem = {
  kind: 'GAME',
  externalId: 126459,
  title: 'Valorant',
  releaseYear: 2020,
  overview: 'A tactical shooter.',
  overviewInEnglish: true,
  imageUrl: null,
};

const watchDetails: CatalogWatchDetails = {
  rating: 8.3,
  ratingCount: 29604,
  genres: ['Ação'],
  runtimeMinutes: 136,
  seasonCount: null,
  episodeCount: null,
  seriesStatus: null,
  trailerUrl: null,
};

const gameDetails: CatalogGameDetails = {
  rating: 9.7,
  ratingCount: 3500,
  genres: ['Tiro'],
  themes: ['Ação'],
  gameModes: ['Multijogador'],
  maxOnlinePlayers: null,
  portugueseSupport: [],
  trailerUrl: null,
  storeLinks: [],
};

describe('SuggestedItem', () => {
  let fixture: ComponentFixture<SuggestedItem>;
  let http: HttpTestingController;
  let overviewHeight: number;
  let notifyResize: () => void;

  const element = () => fixture.nativeElement as HTMLElement;
  const overview = () => element().querySelector<HTMLElement>('[id^=overview-]');
  const button = (label: string) =>
    Array.from(element().querySelectorAll('button')).find(
      (candidate) => candidate.textContent?.trim() === label,
    );
  const iconButton = (label: string) =>
    element().querySelector<HTMLButtonElement>(`button[aria-label="${label}"]`)!;
  const statuses = () =>
    Array.from(element().querySelectorAll('[role=status]')).map((region) =>
      region.textContent?.trim(),
    );

  const settle = () => vi.advanceTimersByTimeAsync(600);

  const show = async (item: CatalogItem, expanded = true) => {
    fixture = TestBed.createComponent(SuggestedItem);
    fixture.componentRef.setInput('item', item);
    fixture.componentRef.setInput('expanded', expanded);
    document.body.append(element());
    await settle();
  };

  const showMatrix = async (expanded = true) => {
    await show(matrix, expanded);
    http.expectOne('/api/catalog/MOVIE/603').flush(watchDetails);
    await settle();
  };

  const showValorant = async () => {
    await show(valorant);
    http.expectOne('/api/catalog/GAME/126459').flush(gameDetails);
    await settle();
    return http.expectOne('/api/catalog/GAME/126459/translated-overview');
  };

  beforeEach(() => {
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
    TestBed.configureTestingModule({
      imports: [SuggestedItem],
      providers: [provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
    vi.useRealTimers();
  });

  it('should show the item with its details and overview', async () => {
    await showMatrix();

    expect(element().textContent).toContain('Matrix');
    expect(element().textContent).toContain('Filme · 1999');
    expect(element().textContent).toContain('2h 16min');
    expect(overview()!.textContent?.trim()).toBe('Um hacker descobre a verdade.');
    expect(element().textContent).not.toContain('Sem mais informações.');
    expect(element().querySelector('img')?.getAttribute('src')).toBe(matrix.imageUrl);
  });

  it('should hide the details while it is collapsed', async () => {
    await showMatrix(false);
    const toggle = iconButton('Detalhes de Matrix, Filme · 1999');
    const details = () => document.getElementById(toggle.getAttribute('aria-controls')!)!;
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(details().hidden).toBe(true);
    expect(details().contains(overview())).toBe(true);

    fixture.componentRef.setInput('expanded', true);
    await settle();
    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(details().hidden).toBe(false);
  });

  it('should ask to toggle the details and to remove the item', async () => {
    await showMatrix();
    const events: string[] = [];
    fixture.componentInstance.toggle.subscribe(() => events.push('toggle'));
    fixture.componentInstance.remove.subscribe(() => events.push('remove'));

    iconButton('Detalhes de Matrix, Filme · 1999').click();
    iconButton('Remover Matrix, Filme · 1999').click();
    expect(events).toEqual(['toggle', 'remove']);
  });

  it('should ask only once to remove the item on a double click', async () => {
    await showMatrix();
    let removals = 0;
    fixture.componentInstance.remove.subscribe(() => removals++);

    const button = iconButton('Remover Matrix, Filme · 1999');
    button.dispatchEvent(new MouseEvent('click', { detail: 1 }));
    button.dispatchEvent(new MouseEvent('click', { detail: 2 }));
    expect(removals).toBe(1);
  });

  it('should tell when there is nothing else to show about the item', async () => {
    await show({ ...matrix, overview: null });
    expect(element().textContent).not.toContain('Sem mais informações.');

    http.expectOne('/api/catalog/MOVIE/603').flush({
      ...watchDetails,
      rating: null,
      genres: [],
      runtimeMinutes: null,
    });
    await settle();
    expect(element().textContent).toContain('Sem mais informações.');
  });

  it('should expand and collapse a truncated overview', async () => {
    overviewHeight = 140;
    await showMatrix();
    expect(overview()!.classList).toContain('line-clamp-3');
    expect(button('Ver mais')!.getAttribute('aria-expanded')).toBe('false');
    expect(button('Ver mais')!.getAttribute('aria-controls')).toBe(overview()!.id);

    button('Ver mais')!.click();
    await settle();
    expect(overview()!.classList).not.toContain('line-clamp-3');
    expect(button('Ver mais')).toBeUndefined();
    expect(button('Ver menos')!.getAttribute('aria-expanded')).toBe('true');

    button('Ver menos')!.click();
    await settle();
    expect(overview()!.classList).toContain('line-clamp-3');
    expect(button('Ver mais')).toBeDefined();
  });

  it('should offer to expand the overview only while it does not fit', async () => {
    await showMatrix();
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

  it('should show the translated overview of a game', async () => {
    overviewHeight = 140;
    const translation = await showValorant();
    expect(overview()).toBeNull();
    expect(element().querySelectorAll('p-skeleton')).toHaveLength(3);
    expect(element().textContent).not.toContain('A tactical shooter.');
    expect(statuses()).toEqual(['Detalhes carregados', 'Traduzindo a descrição...']);

    translation.flush({ overview: 'Um jogo de tiro tático.' });
    await settle();
    expect(element().querySelector('p-skeleton')).toBeNull();
    expect(overview()!.textContent?.trim()).toBe('Um jogo de tiro tático.');
    expect(overview()!.getAttribute('lang')).toBeNull();
    expect(button('Ver mais')).toBeDefined();
    expect(element().textContent).toContain('Traduzido automaticamente');
    expect(statuses()).toEqual(['Detalhes carregados', 'Descrição traduzida']);
  });

  it('should translate the overview of a series only available in English', async () => {
    await show(tacoma);
    http.expectOne('/api/catalog/SERIES/86831').flush(watchDetails);
    http
      .expectOne('/api/catalog/SERIES/86831/translated-overview')
      .flush({ overview: 'Um quartel de bombeiros em uma cidade chuvosa.' });
    await settle();

    expect(overview()!.textContent?.trim()).toBe('Um quartel de bombeiros em uma cidade chuvosa.');
    expect(element().textContent).toContain('Traduzido automaticamente');
  });

  it('should show the original overview when the translation fails', async () => {
    (await showValorant()).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await settle();

    expect(overview()!.textContent?.trim()).toBe('A tactical shooter.');
    expect(overview()!.getAttribute('lang')).toBe('en');
    expect(element().textContent).not.toContain('Traduzido automaticamente');
    expect(statuses()).toEqual(['Detalhes carregados', 'Descrição disponível só em inglês']);
  });
});
