import { httpResource } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ClientPayment, ClientPaymentList } from './client-payment-list';

interface PaymentPage {
  pagos: ClientPayment[];
  haySiguiente: boolean;
}

@Component({
  selector: 'app-client-payment-history',
  imports: [RouterLink, MatButtonModule, ClientPaymentList],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="work-heading">
      <div><h1>Historial de pagos</h1><p>Consulta las cuotas que ya pagaste en tus créditos.</p></div>
      <a mat-stroked-button routerLink="/cliente/inicio">Volver a inicio</a>
    </header>

    @if (history.error()) {
      <div class="work-alert" role="alert">
        No se pudo cargar tu historial de pagos.
        <button mat-button type="button" (click)="history.reload()">Reintentar</button>
      </div>
    } @else if (history.isLoading()) {
      <p class="work-skeleton" role="status">Cargando historial de pagos…</p>
    } @else if (history.hasValue()) {
      <section class="work-surface" aria-label="Cuotas pagadas">
        @if (history.value().pagos.length) {
          <app-client-payment-list [payments]="history.value().pagos" />
        } @else {
          <p class="work-empty">{{ page() ? 'No hay pagos en esta página.' : 'Todavía no tienes pagos registrados.' }}</p>
        }
      </section>
      @if (page() || history.value().haySiguiente) {
        <nav class="pagination" aria-label="Páginas del historial">
          @if (page() > 0) {
            <a mat-stroked-button routerLink="." [queryParams]="{ pagina: page() - 1 || null }">Anterior</a>
          }
          <span role="status">Página {{ page() + 1 }}</span>
          @if (history.value().haySiguiente) {
            <a mat-stroked-button routerLink="." [queryParams]="{ pagina: page() + 1 }">Siguiente</a>
          }
        </nav>
      }
    }
  `,
  styles: `
    :host { display: block; }
    .pagination {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: flex-end;
      gap: var(--ds-space-3);
      margin-block-start: var(--ds-space-4);
      color: var(--ds-muted-foreground);
    }
  `,
})
export class ClientPaymentHistory {
  private readonly params = toSignal(inject(ActivatedRoute).queryParamMap);
  protected readonly page = computed(() => {
    const page = Number(this.params()?.get('pagina'));
    return Number.isSafeInteger(page) && page >= 0 ? page : 0;
  });
  protected readonly history = httpResource<PaymentPage>(() => ({
    url: '/api/cliente/resumen/pagos',
    params: { pagina: this.page() },
  }));
}
