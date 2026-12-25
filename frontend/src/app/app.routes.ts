import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth-guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  {
    path: 'login',
    title: 'Entrar | Linkup',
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
    ],
  },
];
