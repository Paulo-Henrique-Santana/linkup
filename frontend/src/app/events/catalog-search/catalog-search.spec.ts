import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CatalogItem } from '../catalog-item';
import { EventType } from '../event-type';
import { CatalogSearch } from './catalog-search';

const matrix: CatalogItem = {
  kind: 'MOVIE',
  externalId: 603,
  title: 'Matrix',
  releaseYear: 1999,
  overview: 'Um hacker descobre a verdade.',
  imageUrl: 'https://image.tmdb.org/t/p/w185/matrix.jpg',
};

const unknownSeries: CatalogItem = {
  kind: 'SERIES',
  externalId: 603,
  title: 'Matrix: a série',
  releaseYear: null,
  overview: null,
  imageUrl: null,
};

describe('CatalogSearch', () => {
  let fixture: ComponentFixture<CatalogSearch>;
  let http: HttpTestingController;

  const element = () => fixture.nativeElement as HTMLElement;
  const field = () => element().querySelector<HTMLInputElement>('input[role=combobox]');
  const options = () =>
    Array.from(element().querySelectorAll<HTMLElement>('li.p-autocomplete-option'));
  const emptyMessage = () =>
    element().querySelector('.p-autocomplete-empty-message')?.textContent?.trim();
  const settle = () => vi.advanceTimersByTimeAsync(600);

  const status = () => element().querySelector('[role=status]')?.textContent?.trim();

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

  const selectMatrix = async () => {
    await typeQuery('matrix');
    await respond('/api/catalog?type=WATCH&query=matrix', [matrix]);
    options()[0].click();
    await settle();
  };

  beforeEach(async () => {
    vi.useFakeTimers();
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
    expect(fixture.componentInstance.selected()).toEqual(matrix);
  });

  it('should show the selected item instead of the field', async () => {
    await selectMatrix();

    expect(fixture.componentInstance.selected()).toEqual(matrix);
    expect(field()).toBeNull();
    expect(document.activeElement?.textContent?.trim()).toBe('Trocar');
    expect(element().textContent).toContain('Matrix');
    expect(element().textContent).toContain('Filme · 1999');
    expect(element().textContent).toContain('Um hacker descobre a verdade.');
  });

  it('should clear the selection and the field when changing the item', async () => {
    await selectMatrix();
    element().querySelector('button')!.click();
    await settle();

    expect(fixture.componentInstance.selected()).toBeNull();
    expect(field()!.value).toBe('');
    expect(options()).toHaveLength(0);
    expect(document.activeElement).toBe(field());
  });

  it('should search games when the type is play', async () => {
    await createSearch('PLAY');
    await typeQuery('zelda');
    await respond('/api/catalog?type=PLAY&query=zelda', []);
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
