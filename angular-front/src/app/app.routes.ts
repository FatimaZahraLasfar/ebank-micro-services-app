import { Routes } from '@angular/router';
import { clientGuard, advisorGuard } from './guards/role.guard';

export const routes: Routes = [
  {
    path: 'accounts',
    loadComponent: () => import('./accounts/accounts').then(m => m.Accounts)
  },
  {
    path: 'bot',
    loadComponent: () => import('./bot-ui/bot-ui').then(m => m.BotUi)
  },
  {
    path: 'credit/request',
    canActivate: [clientGuard],
    loadComponent: () =>
      import('./credit/request/credit-request').then(m => m.CreditRequestComponent)
  },
  {
    path: 'credit/my',
    canActivate: [clientGuard],
    loadComponent: () =>
      import('./credit/dashboard/my-credits').then(m => m.MyCreditsComponent)
  },
  {
    path: 'advisor/credits',
    canActivate: [advisorGuard],
    loadComponent: () =>
      import('./credit/advisor/advisor-dashboard').then(m => m.AdvisorDashboardComponent)
  },
  {
    path: 'notifications',
    canActivate: [clientGuard],
    loadComponent: () => import('./notifications/notifications').then(m => m.Notifications)
  },
  {
    path: 'telegram',
    canActivate: [clientGuard],
    loadComponent: () => import('./telegram/telegram-link').then(m => m.TelegramLink)
  },
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: '**', redirectTo: 'accounts' }
];
