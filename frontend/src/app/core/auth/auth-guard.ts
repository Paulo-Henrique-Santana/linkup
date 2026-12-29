import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { Auth } from './auth';

export const authGuard: CanActivateFn = (_route, { url: returnUrl }) => {
  const auth = inject(Auth);
  const router = inject(Router);

  if (auth.user()) {
    return true;
  }
  return auth.loadUser().pipe(
    map(() => true),
    catchError((error: HttpErrorResponse) =>
      of(
        router.createUrlTree(['/login'], {
          queryParams: { error: error.status === 401 ? null : 'unavailable', returnUrl },
        }),
      ),
    ),
  );
};
