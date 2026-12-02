import { FieldHelp } from '../../shared/ui/field-help/field-help';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal, toObservable } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { catchError, map, of, switchMap } from 'rxjs';
import { ScheduleQuery } from '../../core/services/schedule-query.service';
import { Installment } from '../../core/models/payment.model';
import {
  dateKey,
  installmentStatus,
  scheduleSummary,
  statusLabels,
} from '../../financial-engine/domain/schedule-domain';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { CashPurchaseDetail } from './cash-purchase-detail';
import { PaymentConfirmDialog, type PaymentDialogData, type PaymentReceipt } from './payment-confirm-dialog';
import { ScheduleAccountOverview } from './schedule-account-overview';
@Component({
  selector: 'app-payment-report',
  imports: [
    FieldHelp, CurrencyPipe, DatePipe, FormsModule, RouterLink, MatButtonModule,
    PageHeader, CashPurchaseDetail, ScheduleAccountOverview,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './payment-report.html',
  styleUrl: './payment-report.scss',
})
export class PaymentReport {
  private readonly query = inject(ScheduleQuery);
  private readonly route = inject(ActivatedRoute);
  private readonly dialog = inject(MatDialog);
  private readonly snack = inject(MatSnackBar);
  protected readonly refresh = signal(0);
  private readonly params = toSignal(this.route.paramMap);
  protected get purchaseId() {
    return this.params()?.get('purchaseId') ?? null;
  }
  protected readonly state = toSignal(
    toObservable(computed(() => ({ refresh: this.refresh(), params: this.params() }))).pipe(
      switchMap(({ params }) => {
        const purchaseId = params?.get('purchaseId');
        const request = purchaseId
          ? this.query.purchase(purchaseId)
          : this.query.customer(params?.get('id') ?? '');
        return request.pipe(
          map((data) => ({ data, error: '' })),
          catchError((error) =>
            of({
              data: null,
              error: error instanceof Error ? error.message : 'No se pudo cargar el cronograma',
            }),
          ),
        );
      }),
    ),
  );
  protected readonly purchaseFilter = signal('');
  protected readonly cashPurchase = computed(() =>
    this.state()?.data?.purchases.find((sale) => sale.mode === 'cash' && sale.id === this.purchaseId),
  );
  protected readonly statusFilter = signal('');
  protected readonly from = signal('');
  protected readonly to = signal('');
  protected readonly order = signal('date');
  protected readonly summary = computed(() => scheduleSummary(this.state()?.data?.items ?? []));
  protected readonly balances = computed(() => {
    const result = new Map<string,{opening:number; closing:number}>();
    const balances = new Map<string, number>();
    const terms = [...(this.state()?.data?.items ?? [])].sort((a,b) => b.number - a.number);
    for (const term of terms) {
      const closing = balances.get(term.purchaseId) ?? 0;
      const opening = closing + Math.round(term.amortization * 100);
      result.set(term.id,{opening:opening/100,closing:closing/100});
      balances.set(term.purchaseId,opening);
    }
    return result;
  });
  protected readonly rows = computed(() => {
    const items = this.state()?.data?.items ?? [];
    return items
      .filter(
        (item) =>
          (!this.purchaseFilter() || item.purchaseId === this.purchaseFilter()) &&
          (!this.statusFilter() || installmentStatus(item) === this.statusFilter()) &&
          (!this.from() || dateKey(item.dueDate) >= dateKey(this.from())) &&
          (!this.to() || dateKey(item.dueDate) <= dateKey(this.to())),
      )
      .sort((a, b) =>
        this.order() === 'amount'
          ? b.installmentAmount + b.lateAmount - (a.installmentAmount + a.lateAmount)
          : this.order() === 'status'
            ? installmentStatus(a).localeCompare(installmentStatus(b))
            : dateKey(a.dueDate) - dateKey(b.dueDate),
      );
  });
  protected readonly status = installmentStatus;
  protected readonly labels = statusLabels;
  protected pay(item: Installment) {
    const state = this.state()?.data;
    if (!state || item.cancelled) return;
    this.dialog
      .open<PaymentConfirmDialog, PaymentDialogData, PaymentReceipt>(PaymentConfirmDialog, {
        width: '520px',
        maxWidth: '95vw',
        data: {
          item,
          clientName: state.client.name,
        },
      })
      .afterClosed()
      .subscribe((receipt) => {
        if (!receipt) return;
        this.refresh.update((v) => v + 1);
        this.snack.open(`Pago completo registrado · Recibo ${receipt.id}`, 'Cerrar', { duration: 4000 });
      });
  }
}
