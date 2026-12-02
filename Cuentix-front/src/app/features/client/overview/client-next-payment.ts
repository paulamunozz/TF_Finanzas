import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { DueTerm } from './client-overview.model';

@Component({
  selector: 'app-client-next-payment',
  imports: [DatePipe, DecimalPipe, MatButtonModule, RouterLink],
  templateUrl: './client-next-payment.html',
  styleUrl: './client-next-payment.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ClientNextPayment {
  readonly due = input.required<DueTerm>();
  readonly symbol = input.required<string>();
  readonly overdueCount = input.required<number>();
  readonly overdueAmount = input.required<number>();

  protected dueLabel(days: number) {
    if (days < 0) return days === -1 ? 'Vencida hace 1 día' : `Vencida hace ${-days} días`;
    if (days === 0) return 'Vence hoy';
    return days === 1 ? 'Vence mañana' : `Faltan ${days} días`;
  }
}
