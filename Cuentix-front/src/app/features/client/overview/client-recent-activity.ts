import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ClientPayment, ClientPaymentList } from '../payments/client-payment-list';

export interface ClientPurchaseMovement {
  id: number;
  tienda: string;
  simbolo: string;
  importe: number;
  fecha: string;
  modalidad: string;
}

@Component({
  selector: 'app-client-recent-activity',
  imports: [DatePipe, DecimalPipe, RouterLink, ClientPaymentList],
  templateUrl: './client-recent-activity.html',
  styleUrl: './client-recent-activity.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ClientRecentActivity {
  readonly payments = input.required<ClientPayment[]>();
  readonly purchases = input.required<ClientPurchaseMovement[]>();
}
