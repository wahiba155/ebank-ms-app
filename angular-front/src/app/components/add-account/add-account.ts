import { Component, inject, signal } from '@angular/core';
import { FormField, FormRoot, form, min, minLength, required } from '@angular/forms/signals';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { RequestStatus } from '../../models/request-state.model';
import { AccountService } from '../../services/account.service';

interface AccountFormModel {
  balance: number | null;
  type: string;
  customerId: number | null;
}

@Component({
  selector: 'app-add-account',
  imports: [FormField, FormRoot, RouterLink],
  templateUrl: './add-account.html',
  styleUrl: './add-account.css',
})
export class AddAccount {
  private readonly accountService = inject(AccountService);
  private readonly router = inject(Router);

  protected readonly model = signal<AccountFormModel>({
    balance: null,
    type: '',
    customerId: null,
  });

  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly accountForm = form(
    this.model,
    (path) => {
      required(path.balance, { message: 'La balance est obligatoire.' });
      min(path.balance, 1000, { message: 'La balance minimale est de 1000.' });

      required(path.type, { message: 'Le type de compte est obligatoire.' });
      minLength(path.type, 4, { message: 'Le type doit contenir au moins 4 caractères.' });

      required(path.customerId, { message: 'Le customer ID est obligatoire.' });
      min(path.customerId, 1, { message: 'Le customer ID doit être supérieur ou égal à 1.' });
    },
    {
      submission: {
        action: async (field) => {
          const value = field().value();
          this.submitting.set(true);
          this.errorMessage.set(null);

          try {
            const state = await firstValueFrom(
              this.accountService.createAccount({
                balance: Number(value.balance),
                type: value.type.trim(),
                customerId: Number(value.customerId),
              }),
            );

            if (state.status === RequestStatus.SUCCESS) {
              await this.router.navigate(['/accounts'], { queryParams: { created: 'true' } });
            } else {
              this.errorMessage.set(state.errorMessage ?? 'Erreur lors de la création du compte.');
            }
          } finally {
            this.submitting.set(false);
          }

          return undefined;
        },
      },
    },
  );
}
