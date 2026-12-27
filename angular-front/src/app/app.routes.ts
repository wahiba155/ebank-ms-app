import { Routes } from '@angular/router';

import { Accounts } from './components/accounts/accounts';
import { AddAccount } from './components/add-account/add-account';
import { Bot } from './components/bot/bot';
import { Customers } from './components/customers/customers';
import { Home } from './components/home/home';
import { roleGuard } from './guards/auth.guard';

const conseiller = { canActivate: [roleGuard], data: { role: 'CONSEILLER' } };

export const routes: Routes = [
  { path: '', component: Home, title: 'Accueil - E-Bank' },
  { path: 'accounts', component: Accounts, title: 'Comptes bancaires - E-Bank', ...conseiller },
  { path: 'add-account', component: AddAccount, title: 'Ajouter un compte - E-Bank', ...conseiller },
  { path: 'customers', component: Customers, title: 'Clients - E-Bank', ...conseiller },
  { path: 'bot', component: Bot, title: 'Assistant bancaire - E-Bank', ...conseiller },
  { path: '**', redirectTo: '' },
];
