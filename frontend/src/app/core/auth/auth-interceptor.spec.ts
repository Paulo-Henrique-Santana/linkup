import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Auth } from './auth';
import { authInterceptor } from './auth-interceptor';

@Component({ template: '' })
class Page {}

describe('authInterceptor', () => {
  let http: HttpTestingController;
  let auth: Auth;
  let navigate: ReturnType<typeof vi.spyOn>;

  const requestFailingWith = (status: number) => {
    const onError = vi.fn();
    TestBed.inject(HttpClient).get('/api/catalog').subscribe({ error: onError });
    http.expectOne('/api/catalog').flush(null, { status, statusText: 'Error' });
    expect(onError).toHaveBeenCalledOnce();
  };

  const logIn = () => {
    auth.loadUser().subscribe();
    http.expectOne('/api/users/me').flush({ name: 'Nelly', avatarUrl: null });
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'login', component: Page },
          { path: 'events/:inviteCode', component: Page },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(Auth);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigate');
  });

  it('should open the login screen once when the session expires', async () => {
    await TestBed.inject(Router).navigateByUrl('/events/3f0c');
    logIn();
    requestFailingWith(401);
    requestFailingWith(401);

    expect(auth.user()).toBeNull();
    expect(navigate).toHaveBeenCalledExactlyOnceWith(['/login'], {
      queryParams: { error: 'session-expired', returnUrl: '/events/3f0c' },
    });
  });

  it('should keep the session on other errors', () => {
    logIn();
    requestFailingWith(503);

    expect(auth.user()).not.toBeNull();
    expect(navigate).not.toHaveBeenCalled();
  });

  it('should leave the redirect to the guard when nobody is logged in', () => {
    requestFailingWith(401);

    expect(navigate).not.toHaveBeenCalled();
  });
});
