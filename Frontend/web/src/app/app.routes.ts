import { Routes } from '@angular/router';
import { ComingSoon } from './core/coming-soon';

/** One feature folder per microservice. To add a screen, replace ComingSoon with your component. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'consumption' },
  {
    path: 'household',
    title: 'Household · WattWise TN',
    loadComponent: () => import('./features/household/meters-page').then((m) => m.MetersPage),
  },
  {
    path: 'consumption',
    title: 'Consumption & bill · WattWise TN',
    loadComponent: () => import('./features/consumption/consumption-page').then((m) => m.ConsumptionPage),
  },
  {
    path: 'consumption/reading',
    title: 'Record a reading · WattWise TN',
    loadComponent: () => import('./features/consumption/reading-page').then((m) => m.ReadingPage),
  },
  { path: 'dashboard', component: ComingSoon, data: { name: 'Dashboard' } },
  { path: 'solar', component: ComingSoon, data: { name: 'Solar' } },
  { path: 'challenges', component: ComingSoon, data: { name: 'Challenges' } },
  { path: 'assistant', component: ComingSoon, data: { name: 'Assistant' } },
  { path: 'power-cuts', component: ComingSoon, data: { name: 'Power cuts' } },
  { path: 'marketplace', component: ComingSoon, data: { name: 'Marketplace' } },
  { path: '**', redirectTo: 'consumption' },
];
