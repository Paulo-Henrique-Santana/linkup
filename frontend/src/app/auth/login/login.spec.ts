import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Login } from './login';

describe('Login', () => {
  const open = async (url: string) => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url, Login);
    return harness.routeNativeElement!;
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'login', component: Login }])],
    });
  });

  it('should offer only the logins with Discord and Google', async () => {
    const element = await open('/login');
    const actions = Array.from(element.querySelectorAll('a, button, input'));

    expect(
      actions.map((action) => [action.textContent?.trim(), action.getAttribute('href')]),
    ).toEqual([
      ['Entrar com Discord', '/api/oauth2/authorization/discord'],
      ['Entrar com Google', '/api/oauth2/authorization/google'],
    ]);
  });

  it.each(['/login?returnUrl=', '/login?error&returnUrl='])(
    'should send the return URL of %s to the login',
    async (url) => {
      const element = await open(`${url}${encodeURIComponent('/events/3f0c?a=b&c=d')}`);

      expect(
        Array.from(element.querySelectorAll('a')).map((link) => link.getAttribute('href')),
      ).toEqual([
        '/api/oauth2/authorization/discord?returnUrl=%2Fevents%2F3f0c%3Fa%3Db%26c%3Dd',
        '/api/oauth2/authorization/google?returnUrl=%2Fevents%2F3f0c%3Fa%3Db%26c%3Dd',
      ]);
    },
  );

  it('should not show an error before a login attempt', async () => {
    const element = await open('/login');

    expect(element.querySelector('p-message')).toBeNull();
  });

  it.each([
    ['/login?error', 'Não foi possível entrar. Tente de novo.'],
    ['/login?error=session-expired', 'Sua sessão expirou. Entre de novo.'],
    [
      '/login?error=unavailable',
      'Não foi possível acessar o Linkup agora. Tente de novo em instantes.',
    ],
  ])('should explain the error of %s', async (url, message) => {
    const element = await open(url);

    expect(element.querySelector('p-message')?.textContent).toContain(message);
  });

  it('should update the message when the error changes with the screen open', async () => {
    const harness = await RouterTestingHarness.create('/login');
    const message = () => harness.routeNativeElement!.querySelector('p-message')?.textContent;

    await harness.navigateByUrl('/login?error=unavailable', Login);
    expect(message()).toContain('Não foi possível acessar o Linkup agora.');

    await harness.navigateByUrl('/login?error=session-expired', Login);
    expect(message()).toContain('Sua sessão expirou.');
  });

  it('should repeat the navigation only when the browser restores the screen', async () => {
    const element = await open('/login?error=session-expired');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl');

    window.dispatchEvent(Object.assign(new Event('pageshow'), { persisted: false }));
    expect(navigate).not.toHaveBeenCalled();

    window.dispatchEvent(Object.assign(new Event('pageshow'), { persisted: true }));
    expect(navigate).toHaveBeenCalledExactlyOnceWith('/login?error=session-expired', {
      onSameUrlNavigation: 'reload',
      replaceUrl: true,
    });
    await navigate.mock.results[0].value;
    expect(element.querySelector('p-message')?.textContent).toContain('Sua sessão expirou.');
  });
});
