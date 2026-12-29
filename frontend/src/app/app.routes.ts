import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth-guard';
import { guestGuard } from './core/auth/guest-guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  {
    path: 'login',
    title: 'Entrar | Linkup',
    canActivate: [guestGuard],
    runGuardsAndResolvers: 'always',
    loadComponent: () => import('./auth/login/login').then((module) => module.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./auth/logged-in-layout/logged-in-layout').then((module) => module.LoggedInLayout),
    children: [
      {
        path: 'events/new',
        title: 'Criar evento | Linkup',
        loadComponent: () =>
          import('./events/create-event/create-event').then((module) => module.CreateEvent),
      },
      {
        path: 'events/:inviteCode',
        title: 'Evento | Linkup',
        loadComponent: () =>
          import('./events/view-event/view-event').then((module) => module.ViewEvent),
      },
    ],
  },
];
