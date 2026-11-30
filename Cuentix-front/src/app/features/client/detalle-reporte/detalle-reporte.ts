import { Component, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ReporteService, DetalleCompra } from '../../../core/services/reporte.service';
import { MatButtonModule } from '@angular/material/button';
import { statusLabels } from '../../../financial-engine/domain/schedule-domain';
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
  protected readonly labels = statusLabels;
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
