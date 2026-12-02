import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Client } from '../../core/models/client.model';
import { PurchaseSchedule } from '../../core/models/payment.model';

@Component({
  selector: 'app-schedule-account-overview',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './schedule-account-overview.html',
  styleUrl: './schedule-account-overview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ScheduleAccountOverview {
  readonly client = input.required<Client>();
  readonly purchases = input<readonly PurchaseSchedule[]>();

  protected readonly history = computed(() =>
    this.purchases()?.slice().sort((a, b) =>
      (b.purchaseDate ?? '').localeCompare(a.purchaseDate ?? '') ||
      b.id.localeCompare(a.id, undefined, { numeric: true }),
    ),
  );
}
