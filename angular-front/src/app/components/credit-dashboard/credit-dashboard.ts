import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { Credit, CreditDashboard as Stats, STATUS_LABELS } from '../../models/credit.model';
import { CreditService } from '../../services/credit.service';
import { getHttpErrorMessage } from '../../services/http-error.util';

@Component({
  selector: 'app-credit-dashboard',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './credit-dashboard.html',
  styleUrl: './credit-dashboard.css',
})
export class CreditDashboard {
  private readonly creditService = inject(CreditService);

  protected readonly labels = STATUS_LABELS;
  protected readonly from = signal('');
  protected readonly to = signal('');
  protected readonly stats = signal<Stats | null>(null);
  protected readonly credits = signal<Credit[]>([]);
  protected readonly error = signal<string | null>(null);
  // Un motif par demande, rangé par référence
  protected readonly reasons: Record<string, string> = {};

  constructor() {
    this.load();
  }

  protected load(): void {
    this.error.set(null);
    forkJoin({
      stats: this.creditService.dashboard(this.from(), this.to()),
      credits: this.creditService.all(this.from(), this.to()),
    }).subscribe({
      next: ({ stats, credits }) => {
        this.stats.set(stats);
        this.credits.set(credits);
      },
      error: (e: HttpErrorResponse) => this.error.set(getHttpErrorMessage(e)),
    });
  }

  protected reset(): void {
    this.from.set('');
    this.to.set('');
    this.load();
  }

  protected decide(reference: string, accepted: boolean): void {
    this.creditService.decide(reference, accepted, this.reasons[reference]).subscribe({
      next: () => this.load(),
      error: (e: HttpErrorResponse) => this.error.set(getHttpErrorMessage(e)),
    });
  }

  protected delay(seconds: number | null): string {
    if (seconds === null) {
      return '-';
    }
    if (seconds < 60) {
      return `${Math.round(seconds)} s`;
    }
    const minutes = Math.round(seconds / 60);
    return minutes < 60 ? `${minutes} min` : `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
  }
}
