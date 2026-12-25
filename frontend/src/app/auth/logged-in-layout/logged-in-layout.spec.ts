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
  const button = () => element().querySelector('button')!;

  const logIn = async (avatarUrl: string | null) => {
    TestBed.inject(Auth).loadUser().subscribe();
    http.expectOne('/api/users/me').flush({ name: 'Nelly', avatarUrl });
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

  it('should show the name and the avatar of the user', async () => {
    await logIn('https://avatar/nelly.png');

    expect(element().textContent).toContain('Nelly');
    expect(element().querySelector('img')?.getAttribute('src')).toBe('https://avatar/nelly.png');
  });

  it('should show an icon for a user without an avatar', async () => {
    await logIn(null);

    expect(element().querySelector('img')).toBeNull();
    expect(element().querySelector('p-avatar .pi-user')).not.toBeNull();
  });

  it('should open the login screen after the logout', async () => {
    await logIn(null);

    button().click();
    await fixture.whenStable();
    expect(button().disabled).toBe(true);

    http
      .expectOne({ method: 'POST', url: '/api/logout' })
      .flush(null, { status: 204, statusText: 'No Content' });
    expect(TestBed.inject(Auth).user()).toBeNull();
    expect(navigate).toHaveBeenCalledExactlyOnceWith('/login');
  });

  it('should show an error and allow another attempt when the logout fails', async () => {
    await logIn(null);

    button().click();
    http.expectOne('/api/logout').flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(element().querySelector('p-message')?.textContent).toContain(
      'Não foi possível sair. Tente de novo.',
    );
    expect(button().disabled).toBe(false);
    expect(navigate).not.toHaveBeenCalled();
  });
});
