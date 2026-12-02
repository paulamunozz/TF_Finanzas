import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ReporteService, DetalleCompra } from '../../../core/services/reporte.service';
import { MatButtonModule } from '@angular/material/button';
import { installmentStatus } from '../../../financial-engine/domain/schedule-domain';
@Component({
  selector: 'app-detalle-reporte',
  imports: [DecimalPipe, DatePipe, RouterLink, MatButtonModule],
  templateUrl: './detalle-reporte.html',
  styleUrl: './detalle-reporte.css',
})
export class DetalleReporte {
  detalle = signal<DetalleCompra | null>(null);
  error = signal('');
  cargando = signal(true);
  protected readonly timeline = computed(() =>
    [...(this.detalle()?.cuotas ?? [])].sort((a, b) => a.numero - b.numero),
  );
  protected readonly next = computed(() => this.timeline().find(term => this.status(term) === 'pending')?.id);
  constructor() {
    const id = inject(ActivatedRoute).snapshot.paramMap.get('purchaseId')!;
    inject(ReporteService)
      .detalle(id)
      .subscribe({
        next: (r) => {
          this.detalle.set(r);
          this.cargando.set(false);
        },
        error: () => {
          this.error.set('No se pudo consultar la compra.');
          this.cargando.set(false);
        },
      });
  }

  protected status(cuota: DetalleCompra['cuotas'][number]) {
    return cuota.fechaVencimiento
      ? installmentStatus({
          cancelled: cuota.cancelado,
          dueDate: cuota.fechaVencimiento.slice(0, 10),
        })
      : cuota.cancelado ? 'paid' : 'pending';
  }
}
