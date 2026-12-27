import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { CreditService } from '../../services/credit.service';
import { getHttpErrorMessage } from '../../services/http-error.util';

@Component({
  selector: 'app-credit-form',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './credit-form.html',
  styleUrl: './credit-form.css',
})
export class CreditForm {
  private readonly creditService = inject(CreditService);

  protected readonly amount = signal<number | null>(null);
  protected readonly duration = signal<number | null>(null);
  protected readonly step = signal<'saisie' | 'confirmation' | 'termine'>('saisie');
  protected readonly sending = signal(false);
  protected readonly reference = signal('');
  protected readonly error = signal<string | null>(null);

  protected readonly valid = computed(() => {
    const amount = this.amount() ?? 0;
    const duration = this.duration() ?? 0;
    return (
      amount >= 1000 &&
      amount <= 500000 &&
      Number.isInteger(duration) &&
      duration >= 6 &&
      duration <= 84
    );
  });

  protected confirm(): void {
    if (!this.valid() || this.sending()) {
      return;
    }
    this.sending.set(true);
    this.error.set(null);
    this.creditService.submit(this.amount()!, this.duration()!).subscribe({
      next: (credit) => {
        this.reference.set(credit.reference);
        this.step.set('termine');
        this.sending.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.error.set(getHttpErrorMessage(e));
        this.sending.set(false);
      },
    });
  }

  protected restart(): void {
    this.amount.set(null);
    this.duration.set(null);
    this.step.set('saisie');
  }
}
