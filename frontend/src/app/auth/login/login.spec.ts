import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Login } from './login';

describe('Login', () => {
  const open = async (url: string) => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url, Login);
    return harness.routeNativeElement!;
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
  });

  it('should offer only the login with Discord', async () => {
    const element = await open('/login');
    const actions = Array.from(element.querySelectorAll('a, button, input'));

    expect(actions.map((action) => action.textContent?.trim())).toEqual(['Entrar com Discord']);
    expect(actions[0].getAttribute('href')).toBe('/api/oauth2/authorization/discord');
  });

  it('should not show an error before a login attempt', async () => {
    const element = await open('/login');

    expect(element.querySelector('p-message')).toBeNull();
  });

  it.each([
    ['/login?error', 'Não foi possível entrar com o Discord. Tente de novo.'],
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
});
