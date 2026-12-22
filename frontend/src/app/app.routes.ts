import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'events/new' },
  {
    path: 'events/new',
    title: 'Criar evento | Linkup',
    loadComponent: () =>
      import('./events/create-event/create-event').then((module) => module.CreateEvent),
  },
];
