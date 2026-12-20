import { AsyncPipe } from '@angular/common';
import { Component, inject } from '@angular/core';

import { RequestStatus } from '../../models/request-state.model';
import { CustomerService } from '../../services/customer.service';

@Component({
  selector: 'app-customers',
  imports: [AsyncPipe],
  templateUrl: './customers.html',
  styleUrl: './customers.css',
})
export class Customers {
  private readonly customerService = inject(CustomerService);

  protected readonly RequestStatus = RequestStatus;
  protected customersState$ = this.customerService.getCustomers();

  reload(): void {
    this.customersState$ = this.customerService.getCustomers();
  }
}
