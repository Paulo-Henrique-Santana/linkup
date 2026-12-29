import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { PrimeNG } from 'primeng/config';
import { linkupTranslation } from '../../translation';
import { CatalogItem } from '../catalog-item';
import { CreateEvent } from './create-event';

const MATRIX: CatalogItem = {
  kind: 'MOVIE',
  externalId: 603,
  title: 'Matrix',
  releaseYear: 1999,
  overview: null,
  overviewInEnglish: false,
  imageUrl: null,
};

const LETHAL_COMPANY: CatalogItem = {
  kind: 'GAME',
  externalId: 212089,
  title: 'Lethal Company',
  releaseYear: 2023,
  overview: null,
  overviewInEnglish: false,
  imageUrl: null,
};

describe('CreateEvent', () => {
  let fixture: ComponentFixture<CreateEvent>;

  const optionButtons = () =>
    Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLElement>('[role=button]'),
    );

  const pressedOptions = () =>
    optionButtons()
      .filter((button) => button.getAttribute('aria-pressed') === 'true')
      .map((button) => button.textContent?.trim());

  const clickOption = async (label: string) => {
    optionButtons()
      .find((button) => button.textContent?.trim() === label)!
      .click();
    await fixture.whenStable();
  };

  const settle = () => vi.advanceTimersByTimeAsync(600);

  const chooseType = async (label: string) => {
    optionButtons()
      .find((button) => button.textContent?.trim() === label)!
      .click();
    await settle();
  };

  const day = (label: string) =>
    document.querySelector<HTMLElement>(`.p-datepicker-day[aria-label="${label}"]`)!;

  const chooseDay = async (label: string) => {
    (fixture.nativeElement as HTMLElement).querySelector<HTMLElement>('#event-date')!.click();
    await settle();
    day(label).click();
    await settle();
  };

  const openAt = async (now: Date) => {
    vi.useFakeTimers({ now });
    fixture = TestBed.createComponent(CreateEvent);
    await settle();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreateEvent],
      providers: [provideHttpClientTesting()],
    }).compileComponents();
    TestBed.inject(PrimeNG).setTranslation(linkupTranslation);
    fixture = TestBed.createComponent(CreateEvent);
    await fixture.whenStable();
  });

  it('should offer watch and play with none selected', () => {
    expect(optionButtons().map((button) => button.textContent?.trim())).toEqual([
      'Assistir',
      'Jogar',
    ]);
    expect(pressedOptions()).toEqual([]);
  });

  it('should keep only the last chosen type selected', async () => {
    await clickOption('Assistir');
    expect(pressedOptions()).toEqual(['Assistir']);

    await clickOption('Jogar');
    expect(pressedOptions()).toEqual(['Jogar']);
  });

  it('should not clear the type when it is clicked again', async () => {
    await clickOption('Jogar');
    await clickOption('Jogar');
    expect(pressedOptions()).toEqual(['Jogar']);
  });

  it('should show the search field only after a type is chosen', async () => {
    const label = () =>
      (fixture.nativeElement as HTMLElement)
        .querySelector('label[for=catalog-search]')
        ?.textContent?.trim();
    expect(label()).toBeUndefined();

    await clickOption('Assistir');
    expect(label()).toBe('O que você sugere assistir?');

    await clickOption('Jogar');
    expect(label()).toBe('O que você sugere jogar?');
  });

  describe('date field', () => {
    const field = () =>
      (fixture.nativeElement as HTMLElement).querySelector<HTMLInputElement>('#event-date');

    beforeEach(() => openAt(new Date(2026, 11, 15, 23, 50)));

    afterEach(() => vi.useRealTimers());

    it('should appear only after a type is chosen', async () => {
      expect(field()).toBeNull();

      await chooseType('Assistir');
      expect(field()).not.toBeNull();
    });

    it('should start with the current day', async () => {
      await chooseType('Assistir');

      expect(field()!.value).toBe('15/12/2026');
      expect(fixture.componentInstance['date']()).toEqual(new Date(2026, 11, 15));
    });

    it('should accept only the current day and the next ones', async () => {
      await chooseType('Assistir');

      await chooseDay('Quarta-feira, Dezembro 16, 2026');
      expect(field()!.value).toBe('16/12/2026');
      expect(fixture.componentInstance['date']()).toEqual(new Date(2026, 11, 16));

      await chooseDay('Segunda-feira, Dezembro 14, 2026');
      expect(field()!.value).toBe('16/12/2026');

      await chooseDay('Terça-feira, Dezembro 15, 2026');
      expect(field()!.value).toBe('15/12/2026');
    });

    it('should not accept typed dates', async () => {
      await chooseType('Assistir');

      expect(field()!.readOnly).toBe(true);
    });

    it('should offer a button to open the calendar', async () => {
      await chooseType('Assistir');
      const button = (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>(
        'button[aria-label="Escolher Data"]',
      )!;

      button.click();
      await settle();
      expect(button.getAttribute('aria-expanded')).toBe('true');
      expect(day('Terça-feira, Dezembro 15, 2026')).not.toBeNull();
    });

    it('should show a different name for each day of the week', async () => {
      await chooseType('Assistir');
      field()!.click();
      await settle();

      const names = Array.from(document.querySelectorAll('.p-datepicker-weekday')).map((name) =>
        name.textContent?.trim(),
      );
      expect(names).toEqual(['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']);
    });

    it('should keep the chosen date when the type changes', async () => {
      await chooseType('Assistir');
      await chooseDay('Quinta-feira, Dezembro 17, 2026');

      await chooseType('Jogar');
      expect(field()!.value).toBe('17/12/2026');
    });

    it('should move to the new day when the current day ends', async () => {
      await chooseType('Assistir');
      expect(field()!.value).toBe('15/12/2026');

      await vi.advanceTimersByTimeAsync(11 * 60_000);
      expect(field()!.value).toBe('16/12/2026');

      await chooseDay('Terça-feira, Dezembro 15, 2026');
      expect(field()!.value).toBe('16/12/2026');
    });

    it('should keep a later date when the current day ends', async () => {
      await chooseType('Assistir');
      await chooseDay('Quinta-feira, Dezembro 17, 2026');

      await vi.advanceTimersByTimeAsync(11 * 60_000);
      expect(field()!.value).toBe('17/12/2026');
    });
  });

  describe('time field', () => {
    const field = () =>
      (fixture.nativeElement as HTMLElement).querySelector<HTMLElement>('#event-time');
    const options = () => Array.from(document.querySelectorAll<HTMLElement>('li[role=option]'));
    const optionTexts = () => options().map((option) => option.textContent?.trim());
    const clearButton = () =>
      (fixture.nativeElement as HTMLElement).querySelector<HTMLElement>(
        '[role=button][aria-label="Limpar horário"]:not([aria-hidden=true])',
      );

    const openOptions = async () => {
      field()!.click();
      await settle();
    };

    const pressKey = async (code: string) => {
      field()!.dispatchEvent(new KeyboardEvent('keydown', { code, bubbles: true }));
      await settle();
    };

    const chooseTime = async (label: string) => {
      await openOptions();
      options()
        .find((option) => option.textContent?.trim() === label)!
        .click();
      await settle();
    };

    beforeEach(async () => {
      Element.prototype.scrollIntoView ??= () => undefined;
      await openAt(new Date(2026, 11, 15, 20, 10));
    });

    afterEach(() => vi.useRealTimers());

    it('should appear only after a type is chosen', async () => {
      expect(field()).toBeNull();

      await chooseType('Assistir');
      expect(field()).not.toBeNull();
    });

    it('should ask for a suggestion', async () => {
      await chooseType('Assistir');

      const label = (fixture.nativeElement as HTMLElement).querySelector('label[for=event-time]');
      expect(label?.textContent?.trim()).toBe('Que horas você sugere?');
    });

    it('should start without a time', async () => {
      await chooseType('Assistir');

      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(clearButton()).toBeNull();
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should offer every half hour of a later day', async () => {
      await chooseType('Assistir');
      await chooseDay('Quarta-feira, Dezembro 16, 2026');
      await openOptions();

      expect(optionTexts()).toHaveLength(48);
      expect(optionTexts().slice(0, 3)).toEqual(['00:00', '00:30', '01:00']);
      expect(optionTexts().at(-1)).toBe('23:30');
    });

    it('should offer only the times from now on when the date is the current day', async () => {
      await chooseType('Assistir');
      await openOptions();

      expect(optionTexts()).toEqual([
        '20:30',
        '21:00',
        '21:30',
        '22:00',
        '22:30',
        '23:00',
        '23:30',
      ]);
    });

    it('should offer the current time until its minute ends', async () => {
      await chooseType('Assistir');
      vi.setSystemTime(new Date(2026, 11, 15, 20, 30, 50));
      await vi.advanceTimersByTimeAsync(2_000);
      await openOptions();
      expect(optionTexts()[0]).toBe('20:30');

      await vi.advanceTimersByTimeAsync(10_000);
      await openOptions();
      expect(optionTexts()[0]).toBe('21:00');
    });

    it('should tell when the current day has no times left', async () => {
      await openAt(new Date(2026, 11, 15, 23, 20));
      await chooseType('Assistir');
      await chooseTime('23:30');

      await vi.advanceTimersByTimeAsync(11 * 60_000);
      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(fixture.componentInstance['time']()).toBeNull();

      await openOptions();
      expect(options()).toEqual([]);
      expect(document.querySelector('.p-select-empty-message')?.textContent?.trim()).toBe(
        'Não há mais horários para hoje',
      );
    });

    it('should offer only the times from now on after midnight', async () => {
      await openAt(new Date(2026, 11, 15, 23, 50));
      await chooseType('Assistir');
      await vi.advanceTimersByTimeAsync(41 * 60_000);
      await openOptions();

      expect(optionTexts()[0]).toBe('01:00');
    });

    it('should close the list when one of its times passes', async () => {
      await chooseType('Assistir');
      await vi.advanceTimersByTimeAsync(20 * 60_000);
      await openOptions();
      expect(field()!.getAttribute('aria-expanded')).toBe('true');

      await vi.advanceTimersByTimeAsync(60_000);
      expect(field()!.getAttribute('aria-expanded')).toBe('false');
      expect(options()).toEqual([]);
    });

    it('should clear the chosen time when it passes', async () => {
      await chooseType('Assistir');
      await chooseTime('20:30');

      await vi.advanceTimersByTimeAsync(15 * 60_000);
      expect(field()!.textContent?.trim()).toBe('20:30');

      await vi.advanceTimersByTimeAsync(10 * 60_000);
      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should keep the chosen time in another date only when it has not passed', async () => {
      await chooseType('Assistir');
      await chooseDay('Quarta-feira, Dezembro 16, 2026');
      await chooseTime('22:00');

      await chooseDay('Terça-feira, Dezembro 15, 2026');
      expect(field()!.textContent?.trim()).toBe('22:00');

      await chooseDay('Quarta-feira, Dezembro 16, 2026');
      await chooseTime('08:00');

      await chooseDay('Terça-feira, Dezembro 15, 2026');
      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should clear the chosen time with the clear button', async () => {
      document.body.append(fixture.nativeElement);
      await chooseType('Assistir');
      await chooseTime('20:30');
      expect(field()!.textContent?.trim()).toBe('20:30');
      expect(fixture.componentInstance['time']()).toBe('20:30');

      field()!.blur();
      clearButton()!.click();
      await settle();
      expect(document.activeElement).toBe(field());
      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(field()!.getAttribute('aria-expanded')).toBe('false');
      expect(clearButton()).toBeNull();
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should clear the chosen time with the Delete key', async () => {
      await chooseType('Assistir');
      await chooseTime('20:30');

      await pressKey('Delete');
      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should not choose the time again after clearing it with the list open', async () => {
      await chooseType('Assistir');
      await chooseTime('20:30');
      await openOptions();

      await pressKey('Delete');
      expect(field()!.getAttribute('aria-expanded')).toBe('false');

      await pressKey('Tab');
      expect(field()!.textContent?.trim()).toBe('Opcional');
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should keep the chosen time when the type changes', async () => {
      await chooseType('Assistir');
      await chooseTime('20:30');

      await chooseType('Jogar');
      expect(field()!.textContent?.trim()).toBe('20:30');
    });
  });

  describe('create button', () => {
    let http: HttpTestingController;

    const element = () => fixture.nativeElement as HTMLElement;
    const button = () =>
      Array.from(element().querySelectorAll('button')).find(
        (candidate) => candidate.textContent?.trim() === 'Criar evento',
      );
    const message = () => element().querySelector<HTMLElement>('p-message');
    const creation = () => http.expectOne({ method: 'POST', url: '/api/events' });

    const create = async () => {
      button()!.click();
      await settle();
    };

    beforeEach(async () => {
      await openAt(new Date(2026, 11, 15, 23, 50));
      http = TestBed.inject(HttpTestingController);
    });

    afterEach(() => {
      http.verify();
      vi.useRealTimers();
    });

    it('should appear only after a type is chosen', async () => {
      expect(button()).toBeUndefined();

      await chooseType('Assistir');
      expect(button()).toBeDefined();
    });

    it('should create the event on the current day and without suggestions by default', async () => {
      await chooseType('Assistir');
      await create();

      expect(creation().request.body).toEqual({
        date: '2026-12-15',
        suggestedTime: null,
        suggestedItems: [],
      });
    });

    it('should create the event with the suggested time and items', async () => {
      await chooseType('Assistir');
      await chooseDay('Quinta-feira, Dezembro 17, 2026');
      fixture.componentInstance['time'].set('20:30');
      fixture.componentInstance['suggestedItems'].set([LETHAL_COMPANY, MATRIX]);
      await create();
      http.match(({ url }) => url.startsWith('/api/catalog/'));

      expect(creation().request.body).toEqual({
        date: '2026-12-17',
        suggestedTime: '20:30',
        suggestedItems: [
          { kind: 'GAME', externalId: 212089 },
          { kind: 'MOVIE', externalId: 603 },
        ],
      });
    });

    it('should create the event on the chosen day', async () => {
      await chooseType('Jogar');
      await chooseDay('Quinta-feira, Dezembro 17, 2026');
      await create();

      expect(creation().request.body).toMatchObject({ date: '2026-12-17' });
    });

    it('should create the event on the local day in a time zone ahead of UTC', async () => {
      const { timeZone } = Intl.DateTimeFormat().resolvedOptions();
      vi.stubEnv('TZ', 'Europe/Berlin');
      try {
        await openAt(new Date(2026, 11, 15, 0, 10));
        await chooseType('Assistir');
        await create();

        expect(creation().request.body).toMatchObject({ date: '2026-12-15' });
      } finally {
        vi.stubEnv('TZ', timeZone);
        vi.unstubAllEnvs();
      }
    });

    it('should open the event only once after creating it', async () => {
      const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
      await chooseType('Assistir');
      await create();
      expect(navigate).not.toHaveBeenCalled();

      creation().flush({ id: 7, inviteCode: '3f0c', date: '2026-12-15', status: 'VOTING' });
      await create();
      expect(navigate).toHaveBeenCalledExactlyOnceWith(['/events', '3f0c']);
    });

    it('should load the whole page when the event screen cannot be opened', async () => {
      const assign = vi.fn();
      vi.stubGlobal('location', { assign });
      try {
        vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(
          new Error('chunk not found'),
        );
        await chooseType('Assistir');
        await create();
        creation().flush({ id: 7, inviteCode: '3f0c', date: '2026-12-15', status: 'VOTING' });
        await settle();

        expect(assign).toHaveBeenCalledExactlyOnceWith('/events/3f0c');
      } finally {
        vi.unstubAllGlobals();
      }
    });

    it('should not create the event twice while the creation is in progress', async () => {
      await chooseType('Assistir');
      await create();
      expect(button()!.getAttribute('aria-disabled')).toBe('true');
      await create();

      creation();
    });

    it('should block the choices only while the creation is in progress', async () => {
      const blocked = () =>
        ['#catalog-search', '#event-date', '#event-time'].map(
          (id) => !!element().querySelector(id)!.closest('[inert]'),
        );
      await chooseType('Assistir');
      expect(blocked()).toEqual([false, false, false]);

      await create();
      expect(blocked()).toEqual([true, true, true]);
      expect(button()!.closest('[inert]')).toBeNull();

      creation().flush(null, { status: 500, statusText: 'Server Error' });
      await settle();
      expect(blocked()).toEqual([false, false, false]);
    });

    it.each([
      [400, 'Uma das sugestões não está mais disponível. Remova-a e tente de novo.'],
      [
        503,
        'Não foi possível consultar os filmes e jogos. Tente de novo em instantes ou remova as sugestões.',
      ],
    ])('should tell when the suggestions cause a failure with status %i', async (status, text) => {
      await chooseType('Assistir');
      fixture.componentInstance['suggestedItems'].set([MATRIX]);
      await create();
      http.expectOne('/api/catalog/MOVIE/603');
      creation().flush(null, { status, statusText: 'Error' });
      await settle();
      expect(message()?.textContent?.trim()).toBe(text);

      fixture.componentInstance['suggestedItems'].set([]);
      await create();
      creation().flush(null, { status, statusText: 'Error' });
      await settle();
      expect(message()?.textContent?.trim()).toBe(
        'Não foi possível criar o evento. Tente de novo.',
      );
    });

    it('should keep the choices and allow another attempt when the creation fails', async () => {
      await chooseType('Assistir');
      await chooseDay('Quinta-feira, Dezembro 17, 2026');
      fixture.componentInstance['time'].set('20:30');
      fixture.componentInstance['suggestedItems'].set([MATRIX]);
      await create();
      http.expectOne('/api/catalog/MOVIE/603');
      creation().flush(null, { status: 500, statusText: 'Server Error' });
      await settle();

      expect(message()?.textContent?.trim()).toBe(
        'Não foi possível criar o evento. Tente de novo.',
      );
      expect(pressedOptions()).toEqual(['Assistir']);

      await create();
      expect(message()).toBeNull();
      expect(creation().request.body).toEqual({
        date: '2026-12-17',
        suggestedTime: '20:30',
        suggestedItems: [{ kind: 'MOVIE', externalId: 603 }],
      });
    });
  });

  describe('when the type changes after a search', () => {
    const element = () => fixture.nativeElement as HTMLElement;
    const field = () => element().querySelector<HTMLInputElement>('#catalog-search');
    const options = () =>
      Array.from(element().querySelectorAll<HTMLElement>('li.p-autocomplete-option'));

    const typeText = (text: string) => {
      field()!.value = text;
      field()!.dispatchEvent(new Event('input', { bubbles: true }));
    };

    beforeEach(async () => {
      Element.prototype.scrollIntoView ??= () => undefined;
      vi.useFakeTimers();
      await chooseType('Assistir');
    });

    afterEach(() => vi.useRealTimers());

    it('should keep the suggested items', async () => {
      typeText('matrix');
      await settle();
      TestBed.inject(HttpTestingController)
        .expectOne('/api/catalog?type=WATCH&query=matrix')
        .flush([MATRIX]);
      await settle();
      options()[0].click();
      await settle();
      expect(element().textContent).toContain('Filme · 1999');

      await chooseType('Jogar');
      expect(element().textContent).toContain('Filme · 1999');
      expect(field()!.value).toBe('');

      await chooseType('Assistir');
      expect(element().textContent).toContain('Filme · 1999');
      expect(fixture.componentInstance['suggestedItems']()).toHaveLength(1);
    });

    it('should cancel the search that was about to start', async () => {
      typeText('matrix');
      await chooseType('Jogar');

      TestBed.inject(HttpTestingController).expectNone(() => true);
      expect(field()!.value).toBe('');
    });
  });
});
