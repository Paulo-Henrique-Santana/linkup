import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of, timeout } from 'rxjs';
import { Auth } from './auth';

export const guestGuard: CanActivateFn = () => {
  const auth = inject(Auth);
  const eventsUrl = inject(Router).createUrlTree(['/events/new']);

  if (auth.user()) {
    return eventsUrl;
  }
  return auth.loadUser().pipe(
    timeout(5000),
    map(() => eventsUrl),
    catchError(() => of(true)),
  );
};
