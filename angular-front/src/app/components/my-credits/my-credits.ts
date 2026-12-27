import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';

import { ClientNotification, Credit, STATUS_LABELS } from '../../models/credit.model';
import { CreditService } from '../../services/credit.service';
import { getHttpErrorMessage } from '../../services/http-error.util';

@Component({
  selector: 'app-my-credits',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './my-credits.html',
  styleUrl: './my-credits.css',
})
export class MyCredits {
  private readonly creditService = inject(CreditService);

  protected readonly labels = STATUS_LABELS;
  protected readonly credits = signal<Credit[]>([]);
  protected readonly notifications = signal<ClientNotification[]>([]);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.reload();
  }

  protected reload(): void {
    this.error.set(null);
    const error = (e: HttpErrorResponse) => this.error.set(getHttpErrorMessage(e));
    this.creditService.mine().subscribe({ next: (list) => this.credits.set(list), error });
    this.creditService
      .notifications()
      .subscribe({ next: (list) => this.notifications.set(list), error });
  }

  protected markSeen(id: number): void {
    this.creditService.markSeen(id).subscribe({
      next: () => this.reload(),
      error: (e: HttpErrorResponse) => this.error.set(getHttpErrorMessage(e)),
    });
  }
}
