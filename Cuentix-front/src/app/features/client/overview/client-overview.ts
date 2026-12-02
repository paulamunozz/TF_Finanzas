import { DecimalPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { FieldHelp } from '../../../shared/ui/field-help/field-help';
import { ClientPayment } from '../payments/client-payment-list';
import { ClientCreditList } from './client-credit-list';
import { ClientNextPayment } from './client-next-payment';
import { ClientPurchaseMovement, ClientRecentActivity } from './client-recent-activity';
import { ClientCreditSummary, DueTerm, scheduledProgress } from './client-overview.model';

interface Balance extends ClientCreditSummary {
  id: number;
  moneda: string;
  programado: number;
  programadoPagado: number;
  pagado: number;
  pendiente: number;
  vencidas: number;
  proxima: DueTerm | null;
  montoOriginal: number | null;
  cuotasPendientes: number;
  montoVencido: number;
}

interface Overview {
  saldos: Balance[];
  pagos: ClientPayment[];
  movimientos: ClientPurchaseMovement[];
}

@Component({
  selector: 'app-client-overview',
  imports: [
    DecimalPipe, FormsModule, RouterLink, MatButtonModule, FieldHelp,
    ClientRecentActivity, ClientCreditList, ClientNextPayment,
  ],
  templateUrl: './client-overview.html',
  styleUrl: './client-overview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ClientOverview {
  protected readonly name = this.firstName();
  protected readonly data = httpResource<Overview>(() => '/api/cliente/resumen');
  protected readonly selected = signal<number | null>(null);
  protected readonly progress = scheduledProgress;
  protected readonly balance = computed(() => {
    if (!this.data.hasValue()) return null;
    const balances = this.data.value().saldos;
    const selected = balances.find(row => row.id === this.selected());
    return selected ?? [...balances].sort((a, b) => this.daysUntilDue(a) - this.daysUntilDue(b))[0] ?? null;
  });
  protected readonly overdueElsewhere = computed(() => {
    if (!this.data.hasValue()) return false;
    return this.data.value().saldos.some(row => row.id !== this.balance()?.id && row.vencidas > 0);
  });

  private daysUntilDue(balance: Balance): number {
    return balance.proxima?.dias ?? Number.MAX_SAFE_INTEGER;
  }

  private firstName(): string | undefined {
    try {
      const name: unknown = JSON.parse(sessionStorage.getItem('cuentix_usuario') ?? '{}')?.nombre;
      return typeof name === 'string' ? name.trim().split(/\s+/)[0] : undefined;
    } catch {
      return undefined;
    }
  }
}
