import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { PurchaseSchedule } from '../../core/models/payment.model';
import { PageHeader } from '../../shared/ui/page-header/page-header';

@Component({
  selector: 'app-cash-purchase-detail',
  imports: [CurrencyPipe, DatePipe, MatButtonModule, RouterLink, PageHeader],
  templateUrl: './cash-purchase-detail.html',
  styleUrl: './cash-purchase-detail.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CashPurchaseDetail {
  readonly purchase = input.required<PurchaseSchedule>();
}
