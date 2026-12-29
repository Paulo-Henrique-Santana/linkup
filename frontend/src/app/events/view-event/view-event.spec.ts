import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EventDetails } from '../event-details';
import { ViewEvent } from './view-event';

const EVENT: EventDetails = {
  date: '2026-12-17',
  createdByCurrentUser: false,
  participants: [
    { name: 'Nelly', avatarUrl: 'https://avatar/nelly.png' },
    { name: 'Phibi', avatarUrl: null },
  ],
  suggestedItems: [
    {
      kind: 'GAME',
      externalId: 212089,
      title: 'Lethal Company',
      releaseYear: 2023,
      imageUrl: null,
      suggestedBy: 'Nelly',
    },
    {
      kind: 'MOVIE',
      externalId: 603,
      title: 'Matrix',
      releaseYear: 1999,
      imageUrl: 'https://image/matrix.jpg',
      suggestedBy: 'Phibi',
    },
    {
      kind: 'SERIES',
      externalId: 603,
      title: 'Matrix: a série',
      releaseYear: null,
      imageUrl: null,
      suggestedBy: 'Nelly',
    },
  ],
  suggestedTimes: [
    { time: '08:00', suggestedBy: 'Phibi' },
    { time: '20:30', suggestedBy: 'Nelly' },
  ],
};

describe('ViewEvent', () => {
  let fixture: ComponentFixture<ViewEvent>;
  let http: HttpTestingController;

  const element = () => fixture.nativeElement as HTMLElement;
  const text = (node?: Element | null) => node?.textContent?.replace(/\s+/g, ' ').trim();
  const heading = () => element().querySelector('h1');
  const message = () => text(element().querySelector('p-message'));
  const retryButton = () => element().querySelector<HTMLButtonElement>('button');
  const joinRequest = (inviteCode = '3f0c') =>
    http.expectOne({ method: 'POST', url: `/api/events/${inviteCode}/participants` });
  const listOf = (label: string) => {
    const title = Array.from(element().querySelectorAll('h2')).find(
      (candidate) => text(candidate) === label,
    );
    const list = title && element().querySelector(`ul[aria-labelledby="${title.id}"]`);
    return list
      ? Array.from(list.querySelectorAll('li')).map((item) =>
          Array.from(item.querySelectorAll('p, span:not(.p-avatar-icon)')).map(text),
        )
      : undefined;
  };

  const settle = async () => {
    await new Promise((resolve) => setTimeout(resolve));
    TestBed.tick();
  };

  const open = async (event: EventDetails) => {
    joinRequest().flush(event);
    await fixture.whenStable();
  };

  const fail = async (status: number) => {
    joinRequest().flush(null, { status, statusText: 'Error' });
    await fixture.whenStable();
  };

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ViewEvent);
    fixture.componentRef.setInput('inviteCode', '3f0c');
    document.body.append(element());
    await settle();
  });

  afterEach(() => http.verify());

  it('should tell that the event is opening', async () => {
    expect(text(element().querySelector('[role=status]'))).toBe('Abrindo o evento...');
    expect(heading()).toBeNull();

    await open(EVENT);
    expect(element().querySelector('[role=status]')).toBeNull();
  });

  it('should show the day of the event and focus it', async () => {
    await open(EVENT);

    expect(text(heading())).toBe('quinta-feira, 17 de dezembro de 2026');
    expect(document.activeElement).toBe(heading());
  });

  it('should show the day of the event in a time zone behind UTC', async () => {
    const { timeZone } = Intl.DateTimeFormat().resolvedOptions();
    vi.stubEnv('TZ', 'America/Sao_Paulo');
    try {
      await open(EVENT);
      expect(text(heading())).toBe('quinta-feira, 17 de dezembro de 2026');
    } finally {
      vi.stubEnv('TZ', timeZone);
      vi.unstubAllEnvs();
    }
  });

  it('should separate the suggested items by type, with who suggested them', async () => {
    await open(EVENT);

    expect(listOf('Para assistir')).toEqual([
      ['Matrix', 'Filme · 1999', 'Sugerido por Phibi'],
      ['Matrix: a série', 'Série', 'Sugerido por Nelly'],
    ]);
    expect(listOf('Para jogar')).toEqual([['Lethal Company', 'Jogo · 2023', 'Sugerido por Nelly']]);
    expect(element().querySelector('app-item-poster img')?.getAttribute('src')).toBe(
      'https://image/matrix.jpg',
    );
  });

  it('should show the suggested times and the participants', async () => {
    await open(EVENT);

    expect(listOf('Horários')).toEqual([
      ['08:00', 'Sugerido por Phibi'],
      ['20:30', 'Sugerido por Nelly'],
    ]);
    expect(listOf('Participantes')).toEqual([['Nelly'], ['Phibi']]);
    const avatars = Array.from(element().querySelectorAll('app-user-avatar img'));
    expect(avatars.map((avatar) => avatar.getAttribute('src'))).toEqual([
      'https://avatar/nelly.png',
    ]);
    expect(avatars[0].getAttribute('referrerpolicy')).toBe('no-referrer');
  });

  it('should tell when nothing was suggested', async () => {
    await open({ ...EVENT, suggestedItems: [], suggestedTimes: [] });

    expect(element().textContent).toContain('Nenhuma sugestão ainda.');
    expect(element().textContent).toContain('Nenhum horário sugerido ainda.');
    expect(listOf('Para assistir')).toBeUndefined();
    expect(listOf('Para jogar')).toBeUndefined();
  });

  it('should show the invite link only to the creator', async () => {
    await open(EVENT);
    expect(element().querySelector('app-invite-link')).toBeNull();

    fixture.componentRef.setInput('inviteCode', 'other');
    await settle();
    joinRequest('other').flush({ ...EVENT, createdByCurrentUser: true });
    await fixture.whenStable();
    expect(element().querySelector<HTMLInputElement>('app-invite-link input')?.value).toBe(
      `${location.origin}/events/other`,
    );
  });

  it.each([400, 404])('should tell that the event was not found on status %i', async (status) => {
    await fail(status);

    expect(message()).toBe('Evento não encontrado. Confira o link com quem convidou você.');
    expect(retryButton()).toBeNull();
  });

  it('should allow another attempt when the event cannot be opened', async () => {
    await fail(500);
    expect(message()).toBe('Não foi possível abrir o evento. Tente de novo.');

    retryButton()!.click();
    await settle();
    expect(retryButton()!.getAttribute('aria-disabled')).toBe('true');
    await open(EVENT);
    expect(message()).toBeUndefined();
    expect(heading()).not.toBeNull();
  });
});
