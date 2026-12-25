import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import { pt_BR } from 'primelocale/js/pt_BR.js';
import { primeUiLicense } from '@app/primeui-license';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth-interceptor';
import { LinkupPreset } from './theme';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    providePrimeNG({
      theme: {
        preset: LinkupPreset,
        options: {
          darkModeSelector: '.app-dark',
          cssLayer: {
            name: 'primeng',
            order: 'theme, base, primeng',
          },
        },
      },
      translation: pt_BR,
      license: primeUiLicense,
    }),
  ],
};
