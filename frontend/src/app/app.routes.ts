import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'events/new' },
  {
    path: 'login',
    title: 'Entrar | Linkup',
    loadComponent: () => import('./auth/login/login').then((module) => module.Login),
  },
  {
    path: 'events/new',
    title: 'Criar evento | Linkup',
    loadComponent: () =>
      import('./events/create-event/create-event').then((module) => module.CreateEvent),
  },
];
