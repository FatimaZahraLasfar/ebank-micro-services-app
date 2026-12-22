import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { CreditRequestComponent } from './credit/request/credit-request';
import { MyCreditsComponent } from './credit/dashboard/my-credits';

export const routes: Routes = [
  { path: 'accounts', component: Accounts },
  { path: 'bot', component: BotUi },
  { path: 'credit/request', component: CreditRequestComponent },
  { path: 'credit/my', component: MyCreditsComponent },
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: '**', redirectTo: 'accounts' }
];
