import { Routes } from '@angular/router';

import { Accounts } from './components/accounts/accounts';
import { AddAccount } from './components/add-account/add-account';
import { Bot } from './components/bot/bot';
import { CreditForm } from './components/credit-form/credit-form';
import { Customers } from './components/customers/customers';
import { Home } from './components/home/home';
import { roleGuard } from './guards/auth.guard';
import { MyCredits } from './components/my-credits/my-credits';
import { CreditDashboard } from './components/credit-dashboard/credit-dashboard';
import { TelegramLink } from './components/telegram-link/telegram-link';

const conseiller = { canActivate: [roleGuard], data: { role: 'CONSEILLER' } };
const client = { canActivate: [roleGuard], data: { role: 'CLIENT' } };

export const routes: Routes = [
  { path: '', component: Home, title: 'Accueil - E-Bank' },
  { path: 'accounts', component: Accounts, title: 'Comptes bancaires - E-Bank', ...conseiller },
  { path: 'add-account', component: AddAccount, title: 'Ajouter un compte - E-Bank', ...conseiller },
  { path: 'customers', component: Customers, title: 'Clients - E-Bank', ...conseiller },
  { path: 'bot', component: Bot, title: 'Assistant bancaire - E-Bank', ...conseiller },
  { path: 'credit-dashboard', component: CreditDashboard, title: 'Tableau de bord - E-Bank', ...conseiller },
  { path: 'credit', component: CreditForm, title: 'Demande de crédit - E-Bank', ...client },
  { path: 'my-credits', component: MyCredits, title: 'Mes demandes - E-Bank', ...client },
  { path: 'telegram', component: TelegramLink, title: 'Telegram - E-Bank', ...client },
  { path: '**', redirectTo: '' },
];
