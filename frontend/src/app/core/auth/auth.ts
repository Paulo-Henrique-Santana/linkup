import { HttpClient } from '@angular/common/http';
import { inject, Service, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { CurrentUser } from './current-user';

@Service()
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly currentUser = signal<CurrentUser | null>(null);

  readonly user = this.currentUser.asReadonly();

  loadUser(): Observable<CurrentUser> {
    return this.http
      .get<CurrentUser>('/api/users/me')
      .pipe(tap((user) => this.currentUser.set(user)));
  }

  logout(): Observable<void> {
    return this.http.post<void>('/api/logout', null).pipe(tap(() => this.clear()));
  }

  clear(): void {
    this.currentUser.set(null);
  }
}
