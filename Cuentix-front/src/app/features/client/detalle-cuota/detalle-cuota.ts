import { Component, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { statusLabels } from '../../../financial-engine/domain/schedule-domain';
import {
  ReporteService,
  DetalleCompra,
  CuotaCliente,
} from '../../../core/services/reporte.service';
@Component({
  selector: 'app-detalle-cuota',
  imports: [DecimalPipe, DatePipe, RouterLink],
  templateUrl: './detalle-cuota.html',
  styleUrl: './detalle-cuota.css',
})
export class DetalleCuota {
  compra = signal<DetalleCompra | null>(null);
  detalle = signal<CuotaCliente | null>(null);
  error = signal('');
  cargando = signal(true);
  protected readonly labels = statusLabels;
  constructor() {
    const p = inject(ActivatedRoute).snapshot.paramMap;
    inject(ReporteService)
      .detalle(p.get('purchaseId')!)
      .subscribe({
        next: (r) => {
          this.compra.set(r);
          const c = r.cuotas.find((c) => String(c.id) === p.get('installmentId'));
          this.detalle.set(c ?? null);
          if (!c) this.error.set('La cuota no existe.');
          this.cargando.set(false);
        },
        error: () => {
          this.error.set('No se pudo consultar la cuota.');
          this.cargando.set(false);
        },
      });
  }

  protected status(cuota: DetalleCompra['cuotas'][number]): 'paid' | 'overdue' | 'pending' {
    if (cuota.cancelado) {
      return 'paid';
    }

    if (cuota.fechaVencimiento) {
      const hoy = new Date();
      hoy.setHours(0, 0, 0, 0);

      // Soporta formato ISO (YYYY-MM-DD...)
      const fechaStr = String(cuota.fechaVencimiento).split('T')[0];
      const [anio, mes, dia] = fechaStr.split('-').map(Number);
      const vencimiento = new Date(anio, mes - 1, dia);

      if (vencimiento < hoy) {
        return 'overdue';
      }
    }

    return 'pending';
  }
}
