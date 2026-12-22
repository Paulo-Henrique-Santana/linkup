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
    await TestBed.configureTestingModule({ imports: [CreateEvent] }).compileComponents();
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
});
