import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';

import { CreditService } from '../../services/credit.service';
import { getHttpErrorMessage } from '../../services/http-error.util';

@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  templateUrl: './telegram-link.html',
  styleUrl: './telegram-link.css',
})
export class TelegramLink {
  private readonly creditService = inject(CreditService);

  protected readonly linked = signal(false);
  protected readonly code = signal<{ code: string; expiresAt: string } | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.refresh();
  }

  protected refresh(): void {
    this.error.set(null);
    this.creditService.telegramStatus().subscribe({
      next: ({ linked }) => this.linked.set(linked),
      error: (e: HttpErrorResponse) => this.error.set(getHttpErrorMessage(e)),
    });
  }

  protected generate(): void {
    this.error.set(null);
    this.creditService.telegramCode().subscribe({
      next: (code) => this.code.set(code),
      error: (e: HttpErrorResponse) => this.error.set(getHttpErrorMessage(e)),
    });
  }
}
