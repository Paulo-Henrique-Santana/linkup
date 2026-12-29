import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Auth } from './auth';
import { authGuard } from './auth-guard';

@Component({ template: '' })
class Page {}

describe('authGuard', () => {
  let http: HttpTestingController;
  let router: Router;

  const userRequest = () => vi.waitFor(() => http.expectOne('/api/users/me'));

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClientTesting(),
        provideRouter([
          { path: 'login', component: Page },
          { path: 'protected', component: Page, canActivate: [authGuard] },
          { path: 'other', component: Page, canActivate: [authGuard] },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => http.verify());

  it('should open the route and keep the user when logged in', async () => {
    const navigation = router.navigateByUrl('/protected');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;

    expect(router.url).toBe('/protected');
    expect(TestBed.inject(Auth).user()).toEqual({ name: 'Nelly', avatarUrl: null });
  });

  it('should ask for the user only once', async () => {
    const navigation = router.navigateByUrl('/protected');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;
    await router.navigateByUrl('/other');

    expect(router.url).toBe('/other');
  });

  it('should open the login screen with only the return URL when not logged in', async () => {
    const navigation = router.navigateByUrl('/protected?tab=votes');
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    await navigation;

    expect(router.url).toBe('/login?returnUrl=%2Fprotected%3Ftab%3Dvotes');
  });

  it('should tell that the app is unavailable when the user cannot be loaded', async () => {
    const navigation = router.navigateByUrl('/protected');
    (await userRequest()).flush(null, { status: 500, statusText: 'Server Error' });
    await navigation;

    expect(router.url).toBe('/login?error=unavailable&returnUrl=%2Fprotected');
  });
});
