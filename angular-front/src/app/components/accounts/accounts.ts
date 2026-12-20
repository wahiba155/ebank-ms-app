import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { RequestStatus } from '../../models/request-state.model';
import { AccountService } from '../../services/account.service';

@Component({
  selector: 'app-accounts',
  imports: [AsyncPipe, DatePipe, DecimalPipe, RouterLink],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})
export class Accounts {
  private readonly accountService = inject(AccountService);
  private readonly route = inject(ActivatedRoute);

  protected readonly RequestStatus = RequestStatus;
  protected readonly created = this.route.snapshot.queryParamMap.has('created');
  protected accountsState$ = this.accountService.getAccounts();

  reload(): void {
    this.accountsState$ = this.accountService.getAccounts();
  }
}
