import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Auth } from '../../core/auth/auth';
import { LoggedInLayout } from './logged-in-layout';

describe('LoggedInLayout', () => {
  let fixture: ComponentFixture<LoggedInLayout>;
  let http: HttpTestingController;
  let navigate: ReturnType<typeof vi.spyOn>;

  const element = () => fixture.nativeElement as HTMLElement;
  const menuButton = () => element().querySelector<HTMLElement>('button[aria-haspopup="menu"]')!;
  const menu = () => document.querySelector('.p-menu');
  const logoutItem = () => menu()!.querySelector<HTMLElement>('[role="menuitem"]')!;

  const logIn = async (avatarUrl: string | null) => {
    TestBed.inject(Auth).loadUser().subscribe();
    http.expectOne('/api/users/me').flush({ name: 'Nelly', avatarUrl });
    await fixture.whenStable();
  };

  const openMenu = async () => {
    menuButton().click();
    await fixture.whenStable();
  };

  const logOut = async () => {
    await openMenu();
    logoutItem().querySelector('a')!.click();
    await fixture.whenStable();
  };

  const changeVisibility = async (state: DocumentVisibilityState) => {
    vi.spyOn(document, 'visibilityState', 'get').mockReturnValue(state);
    document.dispatchEvent(new Event('visibilitychange'));
    await fixture.whenStable();
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(LoggedInLayout);
    http = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  afterEach(() => vi.restoreAllMocks());

  it('should show the avatar of the user', async () => {
    await logIn('https://avatar/nelly.png');

    expect(menuButton().textContent).toContain('Conta de Nelly');
    const avatar = menuButton().querySelector('img');
    expect(avatar?.getAttribute('src')).toBe('https://avatar/nelly.png');
    expect(avatar?.getAttribute('referrerpolicy')).toBe('no-referrer');
  });

  it('should show an icon for a user without an avatar', async () => {
    await logIn(null);

    expect(menuButton().querySelector('img')).toBeNull();
    expect(menuButton().querySelector('p-avatar .pi-user')).not.toBeNull();
  });

  it('should link the brand to the create event screen', async () => {
    await logIn(null);

    const brand = element().querySelector('header a')!;
    expect(brand.textContent?.trim()).toBe('Linkup');
    expect(brand.getAttribute('href')).toBe('/events/new');
  });

  it('should credit both sources in the footer', async () => {
    await logIn(null);

    const footer = element().querySelector('footer')!;
    const sources = Array.from(footer.querySelectorAll('dt')).map((term) => ({
      content: term.textContent?.trim(),
      link: term.nextElementSibling?.querySelector('a')?.getAttribute('href'),
    }));
    expect(footer.querySelector('h2')?.textContent).toBe('Créditos');
    expect(sources).toEqual([
      { content: 'Jogos:', link: 'https://www.igdb.com' },
      { content: 'Filmes e séries:', link: 'https://www.themoviedb.org' },
    ]);
    expect(footer.querySelector('img')?.alt).toBe('TMDB');
    expect(footer.querySelector('dl + [lang=en]')?.textContent?.replace(/\s+/g, ' ').trim()).toBe(
      'This product uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.',
    );
  });

  it('should show the name and the logout only in the menu', async () => {
    await logIn(null);
    expect(menu()).toBeNull();
    expect(menuButton().getAttribute('aria-expanded')).toBe('false');
    expect(menuButton().textContent?.trim()).toBe('Conta de Nelly');
    expect(element().textContent).not.toContain('Sair');

    await openMenu();

    expect(menuButton().getAttribute('aria-expanded')).toBe('true');
    expect(menu()?.textContent).toContain('Nelly');
    expect(logoutItem().textContent?.trim()).toBe('Sair');
  });

  it.each(['scroll', 'orientationchange'])('should close the menu on %s', async (event) => {
    await logIn(null);
    await openMenu();

    window.dispatchEvent(new Event(event));
    await fixture.whenStable();

    expect(menuButton().getAttribute('aria-expanded')).toBe('false');
  });

  it('should show the new user when the account changed in another tab', async () => {
    await logIn('https://avatar/nelly.png');

    await changeVisibility('hidden');
    http.expectNone('/api/users/me');

    await changeVisibility('visible');
    http.expectOne('/api/users/me').flush({ name: 'Robin', avatarUrl: 'https://avatar/robin.png' });
    await fixture.whenStable();

    expect(menuButton().textContent).toContain('Conta de Robin');
    expect(menuButton().querySelector('img')?.getAttribute('src')).toBe('https://avatar/robin.png');
  });

  it('should keep the user when the refresh fails', async () => {
    await logIn(null);

    await changeVisibility('visible');
    http.expectOne('/api/users/me').flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(menuButton().textContent).toContain('Conta de Nelly');
  });

  it('should cancel the previous refresh when the tab becomes visible again', async () => {
    await logIn(null);

    await changeVisibility('visible');
    const previous = http.expectOne('/api/users/me');
    await changeVisibility('visible');

    expect(previous.cancelled).toBe(true);
    http.expectOne('/api/users/me');
  });

  it('should not refresh the user during the logout', async () => {
    await logIn(null);
    await changeVisibility('visible');
    const refresh = http.expectOne('/api/users/me');

    await logOut();
    expect(refresh.cancelled).toBe(true);

    await changeVisibility('visible');
    http.expectNone('/api/users/me');
  });

  it('should open the login screen after the logout', async () => {
    await logIn(null);

    await logOut();
    http
      .expectOne({ method: 'POST', url: '/api/logout' })
      .flush(null, { status: 204, statusText: 'No Content' });

    expect(TestBed.inject(Auth).user()).toBeNull();
    expect(navigate).toHaveBeenCalledExactlyOnceWith('/login');
  });

  it('should not log out again while the logout is in progress', async () => {
    await logIn(null);

    await logOut();
    await logOut();

    expect(logoutItem().getAttribute('aria-disabled')).toBe('true');
    http.expectOne('/api/logout');
  });

  it('should show an error and allow another attempt when the logout fails', async () => {
    await logIn(null);

    await logOut();
    http.expectOne('/api/logout').flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(element().querySelector('p-message')?.textContent).toContain(
      'Não foi possível sair. Tente de novo.',
    );
    expect(navigate).not.toHaveBeenCalled();

    await logOut();
    expect(element().querySelector('p-message')).toBeNull();
    http.expectOne('/api/logout');
  });

  it('should close the logout error', async () => {
    await logIn(null);
    await logOut();
    http.expectOne('/api/logout').flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    element().querySelector<HTMLElement>('p-message button')!.click();
    await fixture.whenStable();

    expect(element().querySelector('p-message')).toBeNull();
  });
});
