import { Component, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReporteService, CompraCliente } from '../../../core/services/reporte.service';
import { MatButtonModule } from '@angular/material/button';
@Component({
  selector: 'app-reporte',
  imports: [DatePipe, DecimalPipe, RouterLink, MatButtonModule],
  templateUrl: './reporte.html',
  styleUrl: './reporte.css',
})
export class Reporte {
  filas = signal<CompraCliente[]>([]);
  cargando = signal(true);
  error = signal('');
  constructor() {
    inject(ReporteService)
      .compras()
      .subscribe({
        next: (r) => {
          this.filas.set(r);
          this.cargando.set(false);
        },
        error: () => {
          this.error.set('No se pudieron cargar sus compras. Intente nuevamente.');
          this.cargando.set(false);
        },
      });
  }
}
