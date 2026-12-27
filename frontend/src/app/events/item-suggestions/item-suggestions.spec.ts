import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CatalogItem, CatalogItemKind } from '../catalog-item';
import { EventType } from '../event-type';
import { ItemSuggestions } from './item-suggestions';

const item = (kind: CatalogItemKind, externalId: number, title: string): CatalogItem => ({
  kind,
  externalId,
  title,
  releaseYear: null,
  overview: null,
  overviewInEnglish: false,
  imageUrl: null,
});

const matrix = item('MOVIE', 603, 'Matrix');
const matrixSeries = item('SERIES', 603, 'Matrix: a série');
const dune = item('MOVIE', 438631, 'Duna');
const zelda = item('GAME', 7346, 'Zelda');
const valorant = item('GAME', 126459, 'Valorant');

describe('ItemSuggestions', () => {
  let fixture: ComponentFixture<ItemSuggestions>;
  let http: HttpTestingController;

  const element = () => fixture.nativeElement as HTMLElement;
  const field = () => element().querySelector<HTMLInputElement>('#catalog-search');
  const options = () =>
    Array.from(element().querySelectorAll<HTMLElement>('li.p-autocomplete-option'));
  const toggles = () =>
    Array.from(element().querySelectorAll<HTMLButtonElement>('button[aria-label^="Detalhes de "]'));
  const titleOf = (toggle: HTMLElement) =>
    toggle.getAttribute('aria-label')!.replace(/^Detalhes de (.*), .*$/, '$1');
  const toggleOf = (title: string) => toggles().find((toggle) => titleOf(toggle) === title)!;
  const removeButtonOf = (title: string) =>
    element().querySelector<HTMLButtonElement>(`button[aria-label^="Remover ${title}, "]`)!;
  const suggested = () => toggles().map(titleOf);
  const groups = () =>
    Array.from(element().querySelectorAll('section')).map((section) => {
      const list = section.querySelector('ul')!;
      const heading = document.getElementById(list.getAttribute('aria-labelledby')!)!;
      return {
        label: heading.textContent?.trim(),
        count: heading.nextElementSibling?.textContent?.trim(),
        titles: toggles()
          .filter((toggle) => list.contains(toggle))
          .map(titleOf),
      };
    });
  const expanded = () =>
    toggles()
      .filter((toggle) => toggle.getAttribute('aria-expanded') === 'true')
      .map(titleOf);
  const label = () => element().querySelector('label[for=catalog-search]')?.textContent?.trim();
  const limitNotice = () => element().querySelector('p[role=status]')?.textContent?.trim();
  const groupIcons = () =>
    Array.from(element().querySelectorAll('section h2 i')).map((icon) => icon.className);
  const settle = () => vi.advanceTimersByTimeAsync(600);

  const setType = async (type: EventType) => {
    fixture.componentRef.setInput('type', type);
    await settle();
  };

  const typeQuery = async (value: string) => {
    field()!.value = value;
    field()!.dispatchEvent(new Event('input', { bubbles: true }));
    await settle();
  };

  const searchFor = async (results: CatalogItem[]) => {
    await typeQuery('busca');
    http.expectOne((request) => request.url === '/api/catalog').flush(results);
    await settle();
  };

  const respondDetails = async ({ kind, externalId }: CatalogItem) => {
    http
      .expectOne(`/api/catalog/${kind}/${externalId}`)
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await settle();
  };

  const suggest = async (chosen: CatalogItem) => {
    await searchFor([chosen]);
    options()[0].click();
    await settle();
    await respondDetails(chosen);
  };

  beforeEach(async () => {
    vi.useFakeTimers();
    Element.prototype.scrollIntoView ??= () => undefined;
    TestBed.configureTestingModule({
      imports: [ItemSuggestions],
      providers: [provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ItemSuggestions);
    document.body.append(element());
    await setType('WATCH');
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  it('should ask for a suggestion of the type', async () => {
    expect(label()).toBe('O que você sugere assistir?');

    await setType('PLAY');
    expect(label()).toBe('O que você sugere jogar?');
  });

  it('should show no list before the first suggestion', () => {
    expect(groups()).toEqual([]);
    expect(element().querySelector('ul')).toBeNull();
  });

  it('should add the chosen item and keep the field ready for the next one', async () => {
    await suggest(matrix);

    expect(fixture.componentInstance.items()).toEqual([matrix]);
    expect(groups()).toEqual([{ label: 'Para assistir', count: '1 de 3', titles: ['Matrix'] }]);
    expect(field()!.value).toBe('');
    expect(options()).toHaveLength(0);
    expect(document.activeElement).toBe(toggleOf('Matrix'));
  });

  it('should show the last suggestion first, with only its details expanded', async () => {
    await suggest(matrix);
    await suggest(dune);

    expect(suggested()).toEqual(['Duna', 'Matrix']);
    expect(expanded()).toEqual(['Duna']);
    expect(document.activeElement).toBe(toggleOf('Duna'));
  });

  it('should expand one suggestion at a time and collapse it again', async () => {
    await suggest(matrix);
    await suggest(dune);

    toggleOf('Matrix').click();
    await settle();
    expect(expanded()).toEqual(['Matrix']);

    toggleOf('Matrix').click();
    await settle();
    expect(expanded()).toEqual([]);
  });

  it('should separate the suggestions by type, with the chosen type first', async () => {
    await suggest(matrix);
    await setType('PLAY');
    expect(groups()).toEqual([{ label: 'Para assistir', count: '1 de 3', titles: ['Matrix'] }]);
    expect(expanded()).toEqual(['Matrix']);

    await suggest(zelda);
    expect(groups()).toEqual([
      { label: 'Para jogar', count: '1 de 3', titles: ['Zelda'] },
      { label: 'Para assistir', count: '1 de 3', titles: ['Matrix'] },
    ]);
    expect(document.activeElement).toBe(toggleOf('Zelda'));

    await setType('WATCH');
    await suggest(dune);
    expect(groups()).toEqual([
      { label: 'Para assistir', count: '2 de 3', titles: ['Duna', 'Matrix'] },
      { label: 'Para jogar', count: '1 de 3', titles: ['Zelda'] },
    ]);
    expect(groupIcons()).toEqual(['pi pi-video', 'pi pi-trophy']);
    expect(document.activeElement).toBe(toggleOf('Duna'));
    expect(fixture.componentInstance.items()).toEqual([dune, zelda, matrix]);
  });

  it('should keep the expanded suggestion and focus it on toggle after the groups move', async () => {
    fixture.componentRef.setInput('items', [zelda, matrix, valorant, dune]);
    await settle();
    await Promise.all([zelda, matrix, valorant, dune].map(respondDetails));
    toggleOf('Valorant').click();
    await settle();

    await setType('PLAY');
    expect(suggested()).toEqual(['Zelda', 'Valorant', 'Matrix', 'Duna']);
    expect(expanded()).toEqual(['Valorant']);

    toggleOf('Matrix').click();
    await settle();
    expect(expanded()).toEqual(['Matrix']);
    expect(document.activeElement).toBe(toggleOf('Matrix'));
  });

  it('should clear the search when the type changes', async () => {
    await searchFor([matrix]);
    await setType('PLAY');

    expect(field()!.value).toBe('');
    expect(options()).toHaveLength(0);
  });

  it('should cancel the search that was about to start when an item is chosen', async () => {
    await searchFor([matrix]);
    field()!.value = 'outra busca';
    field()!.dispatchEvent(new Event('input', { bubbles: true }));
    options()[0].click();
    await settle();
    await respondDetails(matrix);

    http.expectNone((request) => request.url === '/api/catalog');
    expect(field()!.value).toBe('');
  });

  it('should add an item only once when it is clicked twice', async () => {
    await searchFor([matrix]);
    const option = options()[0];
    option.click();
    option.click();
    await settle();
    await respondDetails(matrix);

    expect(fixture.componentInstance.items()).toEqual([matrix]);
  });

  it.each([
    {
      type: 'WATCH' as const,
      items: [matrix, matrixSeries, dune],
      heading: 'O que você sugere assistir?',
      notice: 'Para sugerir outro, remova um filme ou série da lista.',
    },
    {
      type: 'PLAY' as const,
      items: [zelda, valorant, item('GAME', 212089, 'Lethal Company')],
      heading: 'O que você sugere jogar?',
      notice: 'Para sugerir outro, remova um jogo da lista.',
    },
  ])('should replace the field with a notice at the limit of $type', async (limit) => {
    await setType(limit.type);
    fixture.componentRef.setInput('items', limit.items.slice(1));
    await settle();
    expect(field()).not.toBeNull();
    expect(limitNotice()).toBe('');

    fixture.componentRef.setInput('items', limit.items);
    await settle();
    await Promise.all(limit.items.map(respondDetails));
    expect(field()).toBeNull();
    expect(label()).toBeUndefined();
    expect(element().querySelector('h2')?.textContent).toBe(limit.heading);
    expect(groups().map(({ count }) => count)).toEqual(['3 de 3']);
    expect(limitNotice()).toBe(limit.notice);
  });

  it('should limit each type to three suggestions', async () => {
    await suggest(matrix);
    await suggest(matrixSeries);
    await suggest(dune);
    expect(field()).toBeNull();
    expect(document.activeElement).toBe(toggleOf('Duna'));

    await setType('PLAY');
    expect(field()).not.toBeNull();
    await suggest(zelda);
    expect(suggested()).toEqual(['Zelda', 'Duna', 'Matrix: a série', 'Matrix']);

    removeButtonOf('Matrix').click();
    await settle();
    await setType('WATCH');
    expect(field()).not.toBeNull();
  });

  it('should remove only the item asked for and focus the one that takes its place', async () => {
    await suggest(matrix);
    await suggest(matrixSeries);
    await suggest(dune);

    removeButtonOf('Matrix: a série').click();
    await settle();
    expect(fixture.componentInstance.items()).toEqual([dune, matrix]);
    expect(document.activeElement).toBe(toggleOf('Matrix'));

    removeButtonOf('Matrix').click();
    await settle();
    expect(document.activeElement).toBe(toggleOf('Duna'));

    removeButtonOf('Duna').click();
    await settle();
    expect(fixture.componentInstance.items()).toEqual([]);
    expect(document.activeElement).toBe(field());
  });

  it('should keep the focus in the group of the removed item while it has others', async () => {
    fixture.componentRef.setInput('items', [zelda, matrix, valorant, dune]);
    await settle();
    await Promise.all([zelda, matrix, valorant, dune].map(respondDetails));
    expect(suggested()).toEqual(['Matrix', 'Duna', 'Zelda', 'Valorant']);

    removeButtonOf('Duna').click();
    await settle();
    expect(document.activeElement).toBe(toggleOf('Matrix'));

    removeButtonOf('Zelda').click();
    await settle();
    expect(document.activeElement).toBe(toggleOf('Valorant'));

    removeButtonOf('Valorant').click();
    await settle();
    expect(groups()).toEqual([{ label: 'Para assistir', count: '1 de 3', titles: ['Matrix'] }]);
    expect(document.activeElement).toBe(toggleOf('Matrix'));
  });

  it('should keep the text of the search when an item is removed', async () => {
    await suggest(matrix);
    await setType('PLAY');
    await suggest(valorant);
    await searchFor([zelda]);

    removeButtonOf('Matrix').click();
    await settle();
    expect(field()!.value).toBe('busca');
  });

  it('should always credit both sources', async () => {
    const credits = () => element().querySelector('footer')!;
    for (const type of ['WATCH', 'PLAY'] as const) {
      await setType(type);
      expect(credits().querySelector('img')?.alt).toBe('TMDB');
      expect(credits().textContent).toContain(
        'not endorsed, certified, or otherwise approved by TMDB',
      );
      expect(credits().querySelector('p a')?.getAttribute('href')).toBe('https://www.igdb.com');
    }
  });
});
