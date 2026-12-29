import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Auth } from './auth';
import { guestGuard } from './guest-guard';

@Component({ template: '' })
class Page {}

describe('guestGuard', () => {
  let http: HttpTestingController;
  let router: Router;

  const userRequest = () => vi.waitFor(() => http.expectOne('/api/users/me'));

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClientTesting(),
        provideRouter([
          { path: 'login', component: Page, canActivate: [guestGuard] },
          { path: 'events/:inviteCode', component: Page },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    vi.useRealTimers();
    http.verify();
  });

  it('should skip the login screen and keep the user when logged in', async () => {
    const navigation = router.navigateByUrl('/login');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;

    expect(router.url).toBe('/events/new');
    expect(TestBed.inject(Auth).user()).toEqual({ name: 'Nelly', avatarUrl: null });
  });

  it('should open the return URL when logged in', async () => {
    const navigation = router.navigateByUrl('/login?returnUrl=%2Fevents%2F3f0c%3Ftab%3Dvotes');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;

    expect(router.url).toBe('/events/3f0c?tab=votes');
  });

  it('should not ask for the user again when it is already loaded', async () => {
    TestBed.inject(Auth).loadUser().subscribe();
    http.expectOne('/api/users/me').flush({ name: 'Nelly', avatarUrl: null });
    await router.navigateByUrl('/login');

    expect(router.url).toBe('/events/new');
  });

  it.each([
    [401, 'Unauthorized'],
    [500, 'Server Error'],
  ])('should open the login screen and keep the error on status %i', async (status, statusText) => {
    const navigation = router.navigateByUrl('/login?error=session-expired');
    (await userRequest()).flush(null, { status, statusText });
    await navigation;

    expect(router.url).toBe('/login?error=session-expired');
  });

  it('should open the login screen when the user takes too long to load', async () => {
    vi.useFakeTimers();
    const navigation = router.navigateByUrl('/login');
    const request = await userRequest();
    await vi.advanceTimersByTimeAsync(5000);
    await navigation;

    expect(request.cancelled).toBe(true);
    expect(router.url).toBe('/login');
  });
});
