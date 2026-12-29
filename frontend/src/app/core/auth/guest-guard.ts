import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of, timeout } from 'rxjs';
import { Auth } from './auth';

export const guestGuard: CanActivateFn = ({ queryParamMap }) => {
  const auth = inject(Auth);
  const returnUrl = inject(Router).parseUrl(queryParamMap.get('returnUrl') ?? '/events/new');

  if (auth.user()) {
    return returnUrl;
  }
  return auth.loadUser().pipe(
    timeout(5000),
    map(() => returnUrl),
    catchError(() => of(true)),
  );
};
