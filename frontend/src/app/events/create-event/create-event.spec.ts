import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CreateEvent } from './create-event';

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

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreateEvent],
      providers: [provideHttpClientTesting()],
    }).compileComponents();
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
      (fixture.nativeElement as HTMLElement).querySelector('label[for=catalog-search]')
        ?.textContent;
    expect(label()).toBeUndefined();

    await clickOption('Assistir');
    expect(label()).toBe('O que vocês vão assistir?');

    await clickOption('Jogar');
    expect(label()).toBe('O que vocês vão jogar?');
  });

  describe('time field', () => {
    const field = () =>
      (fixture.nativeElement as HTMLElement).querySelector<HTMLElement>('#event-time');
    const options = () => Array.from(document.querySelectorAll<HTMLElement>('li[role=option]'));
    const optionTexts = () => options().map((option) => option.textContent?.trim());

    const chooseTime = async (label: string) => {
      field()!.click();
      await fixture.whenStable();
      options()
        .find((option) => option.textContent?.trim() === label)!
        .click();
      await fixture.whenStable();
    };

    beforeEach(() => {
      Element.prototype.scrollIntoView ??= () => undefined;
    });

    it('should appear only after a type is chosen', async () => {
      expect(field()).toBeNull();

      await clickOption('Assistir');
      expect(field()).not.toBeNull();
    });

    it('should start with any time', async () => {
      await clickOption('Assistir');

      expect(field()!.textContent?.trim()).toBe('Qualquer horário');
    });

    it('should offer any time and every half hour of the day', async () => {
      await clickOption('Assistir');
      field()!.click();
      await fixture.whenStable();

      expect(optionTexts()).toHaveLength(49);
      expect(optionTexts().slice(0, 4)).toEqual(['Qualquer horário', '00:00', '00:30', '01:00']);
      expect(optionTexts().at(-1)).toBe('23:30');
    });

    it('should go back to any time after a time is chosen', async () => {
      await clickOption('Assistir');

      await chooseTime('20:30');
      expect(field()!.textContent?.trim()).toBe('20:30');
      expect(fixture.componentInstance['time']()).toBe('20:30');

      await chooseTime('Qualquer horário');
      expect(field()!.textContent?.trim()).toBe('Qualquer horário');
      expect(fixture.componentInstance['time']()).toBeNull();
    });

    it('should keep the chosen time when the type changes', async () => {
      await clickOption('Assistir');
      await chooseTime('20:30');

      await clickOption('Jogar');
      expect(field()!.textContent?.trim()).toBe('20:30');
    });
  });

  describe('when the type changes after a search', () => {
    const element = () => fixture.nativeElement as HTMLElement;
    const field = () => element().querySelector<HTMLInputElement>('#catalog-search');
    const options = () =>
      Array.from(element().querySelectorAll<HTMLElement>('li.p-autocomplete-option'));
    const settle = () => vi.advanceTimersByTimeAsync(600);

    const chooseType = async (label: string) => {
      optionButtons()
        .find((button) => button.textContent?.trim() === label)!
        .click();
      await settle();
    };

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

    it('should discard the selected item', async () => {
      typeText('matrix');
      await settle();
      TestBed.inject(HttpTestingController)
        .expectOne('/api/catalog?type=WATCH&query=matrix')
        .flush([
          {
            kind: 'MOVIE',
            externalId: 603,
            title: 'Matrix',
            releaseYear: 1999,
            overview: null,
            overviewInEnglish: false,
            imageUrl: null,
          },
        ]);
      await settle();
      options()[0].click();
      await settle();
      expect(element().textContent).toContain('Filme · 1999');

      await chooseType('Jogar');
      expect(element().textContent).not.toContain('Matrix');
      expect(field()!.value).toBe('');

      await chooseType('Assistir');
      expect(element().textContent).not.toContain('Matrix');
    });

    it('should cancel the search that was about to start', async () => {
      typeText('matrix');
      await chooseType('Jogar');

      TestBed.inject(HttpTestingController).expectNone(() => true);
      expect(field()!.value).toBe('');
    });
  });
});
