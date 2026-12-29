import { HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { App } from './app';
import { appConfig } from './app.config';

describe('App', () => {
  const userRequest = () =>
    vi.waitFor(() => TestBed.inject(HttpTestingController).expectOne('/api/users/me'));

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [...appConfig.providers, provideHttpClientTesting()],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should open the login page by default', async () => {
    const fixture = TestBed.createComponent(App);
    const navigation = TestBed.inject(Router).navigateByUrl('/');
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    await navigation;
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Entrar no Linkup');
    expect(compiled.querySelector('app-logged-in-layout header')).toBeNull();
  });

  it('should skip the login page when already logged in', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl('/');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(router.url).toBe('/events/new');
    expect(compiled.querySelector('h1')?.textContent).toContain('Criar evento');
  });

  it('should skip the login page when the browser restores it after the login', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl('/login');
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    await navigation;
    await fixture.whenStable();

    window.dispatchEvent(Object.assign(new Event('pageshow'), { persisted: true }));
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await vi.waitFor(() => expect(router.url).toBe('/events/new'));
  });

  it('should require the login to create an event', async () => {
    const fixture = TestBed.createComponent(App);
    const navigation = TestBed.inject(Router).navigateByUrl('/events/new');
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    await navigation;
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Entrar no Linkup');
  });

  it('should show who is logged in on the create event page', async () => {
    const fixture = TestBed.createComponent(App);
    const navigation = TestBed.inject(Router).navigateByUrl('/events/new');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Criar evento');
    expect(compiled.querySelector('app-logged-in-layout header')?.textContent).toContain('Nelly');
  });

  it('should ask for the login before opening an invite', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl('/events/3f0c');
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    await navigation;
    await fixture.whenStable();
    expect(router.url).toBe('/login?returnUrl=%2Fevents%2F3f0c');
    TestBed.inject(HttpTestingController).expectNone('/api/events/3f0c/participants');
  });

  it('should join the event of the invite after the login', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl('/login?returnUrl=%2Fevents%2F3f0c');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;
    expect(router.url).toBe('/events/3f0c');

    const join = await vi.waitFor(() =>
      TestBed.inject(HttpTestingController).expectOne('/api/events/3f0c/participants'),
    );
    join.flush({
      date: '2026-12-17',
      createdByCurrentUser: false,
      participants: [{ name: 'Nelly', avatarUrl: null }],
      suggestedItems: [],
      suggestedTimes: [],
    });
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('17 de dezembro de 2026');
  });

  it('should open the login page when the session expires', async () => {
    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl('/events/new');
    (await userRequest()).flush({ name: 'Nelly', avatarUrl: null });
    await navigation;

    TestBed.inject(HttpClient)
      .get('/api/catalog')
      .subscribe({ error: () => undefined });
    TestBed.inject(HttpTestingController)
      .expectOne('/api/catalog')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    (await userRequest()).flush(null, { status: 401, statusText: 'Unauthorized' });
    await vi.waitFor(() =>
      expect(router.url).toBe('/login?error=session-expired&returnUrl=%2Fevents%2Fnew'),
    );
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('p-message')?.textContent).toContain('Sua sessão expirou.');
  });
});
