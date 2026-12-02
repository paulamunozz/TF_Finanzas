import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ReporteService, CompraCliente } from '../../../core/services/reporte.service';
import { MatButtonModule } from '@angular/material/button';
import { FieldHelp } from '../../../shared/ui/field-help/field-help';
@Component({
  selector: 'app-reporte',
  imports: [DatePipe, DecimalPipe, RouterLink, MatButtonModule, FormsModule, FieldHelp],
  templateUrl: './reporte.html',
  styleUrl: './reporte.css',
})
export class Reporte {
  private readonly reports = inject(ReporteService);
  filas = signal<CompraCliente[]>([]);
  cargando = signal(true);
  error = signal('');
  protected readonly query = signal('');
  protected readonly mode = signal(
    inject(ActivatedRoute).snapshot.queryParamMap.get('modalidad') === 'credito' ? 'credito' : '',
  );
  protected readonly filtered = computed(() => {
    const query = this.query().trim().toLocaleLowerCase('es');
    const mode = this.mode();
    return this.filas().filter(item => {
      const matchesMode = mode === 'credito'
        ? item.modalidad !== 'cash' && item.fecha !== null
        : !mode || item.modalidad === mode;
      return matchesMode && item.tienda.toLocaleLowerCase('es').includes(query);
    }).sort((a, b) => (b.fecha ?? '').localeCompare(a.fecha ?? '') || b.id - a.id);
  });
  constructor() {
    this.load();
  }

  protected load() {
    this.error.set('');
    this.cargando.set(true);
    this.reports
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
