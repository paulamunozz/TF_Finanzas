import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

export interface ClientPayment {
  id: number;
  compraId: number;
  numero: number;
  tienda: string;
  simbolo: string;
  fecha: string | null;
  importe: number;
}

@Component({
  selector: 'app-client-payment-list',
  imports: [DatePipe, DecimalPipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ul class="payment-list">
      @for (payment of payments(); track payment.id) {
        <li>
          <a [routerLink]="['/cliente/reporte/detalle', payment.compraId, 'cuota', payment.id]">
            <span class="payment-icon" aria-hidden="true"></span>
            <span class="payment-description">
              <strong>{{ payment.tienda }}</strong>
              <small>Crédito #{{ payment.compraId }} · Cuota {{ payment.numero }}</small>
              <small>{{ payment.fecha ? (payment.fecha | date: 'd MMM y') : 'Fecha sin registrar' }}</small>
            </span>
            <span class="payment-value">
              <strong>{{ payment.simbolo }} {{ payment.importe | number: '1.2-2' }}</strong>
              <small>Pagada</small>
            </span>
          </a>
        </li>
      }
    </ul>
  `,
  styles: `
    :host { display: block; }
    .payment-list { margin: 0; padding: 0; list-style: none; }
    li { border-block-start: 1px solid var(--ds-border); }
    a {
      display: grid;
      grid-template-columns: auto minmax(0, 1fr) minmax(0, max-content);
      align-items: start;
      gap: var(--ds-space-3);
      padding: var(--ds-space-4) var(--ds-space-5);
      color: var(--ds-foreground);
      text-decoration: none;
      transition: background-color var(--ds-transition);
    }
    a:hover { background: var(--ds-background); }
    a:focus-visible { outline-offset: -3px; }
    .payment-icon {
      display: grid;
      place-items: center;
      width: 1.875rem;
      height: 1.875rem;
      border-radius: 50%;
      background: var(--ds-paid-bg);
      color: var(--ds-paid-text);
    }
    .payment-icon::after {
      content: '';
      width: .64rem;
      height: .38rem;
      border-inline-start: 2px solid;
      border-block-end: 2px solid;
      transform: translateY(-1px) rotate(-45deg);
    }
    .payment-description, .payment-value { min-width: 0; overflow-wrap: anywhere; }
    small { display: block; color: var(--ds-muted-foreground); font-size: var(--ds-font-size-xs); }
    .payment-value { text-align: end; font-variant-numeric: tabular-nums; }
    .payment-value small { color: var(--ds-paid-text); font-weight: var(--ds-font-weight-medium); }
    @media (max-width: 420px) {
      a { gap: var(--ds-space-2); padding-inline: var(--ds-space-3); }
      .payment-value { max-width: 8rem; }
    }
    @media (prefers-reduced-motion: reduce) { a { transition: none; } }
  `,
})
export class ClientPaymentList {
  readonly payments = input.required<ClientPayment[]>();
}
