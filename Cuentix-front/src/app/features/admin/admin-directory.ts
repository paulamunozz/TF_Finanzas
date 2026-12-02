import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { FieldHelp } from '../../shared/ui/field-help/field-help';
import { AdminOperationsService, DirectoryQuery } from './admin-operations.service';

@Component({
  selector: 'app-admin-directory',
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink, MatButtonModule, FieldHelp],
  templateUrl: './admin-directory.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminDirectory {
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(AdminOperationsService);
  protected readonly isUser = this.route.snapshot.data['directory'] === 'users';
  protected readonly defaultStatus = this.isUser ? 'todos' : 'todas';
  protected readonly statuses = this.isUser
    ? [{ id: 'todos', label: 'Todos' }, { id: 'activo', label: 'Activos' }, { id: 'inactivo', label: 'Inactivos' }]
    : [{ id: 'todas', label: 'Todas' }, { id: 'pendiente', label: 'Pendientes' },
       { id: 'vencida', label: 'Vencidas' }, { id: 'pagada', label: 'Pagadas' }];
  protected readonly roles = ['Sin rol', 'Administrador', 'Cliente', 'Comercio'];
  protected search = this.route.snapshot.queryParamMap.get('buscar')?.slice(0, 120) ?? '';
  protected status = this.statuses.find(option => option.id === this.route.snapshot.queryParamMap.get('estado'))?.id
    ?? this.defaultStatus;
  protected role = 0;
  protected newest = false;
  private readonly filters = signal<DirectoryQuery>(this.query(0));
  protected readonly users = this.service.users(() => this.isUser ? this.filters() : undefined);
  protected readonly terms = this.service.terms(() => this.isUser ? undefined : this.filters());
  protected readonly current = computed(() => this.isUser ? this.users : this.terms);
  protected readonly page = computed(() => this.filters().pagina);
  protected readonly result = computed(() => {
    if (this.isUser) return this.users.hasValue() ? this.users.value() : undefined;
    return this.terms.hasValue() ? this.terms.value() : undefined;
  });

  protected apply(page = 0) {
    this.filters.set(this.query(page));
  }

  protected paginate(page: number) {
    this.filters.update(filters => ({ ...filters, pagina: page }));
  }

  protected reset() {
    this.search = '';
    this.status = this.defaultStatus;
    this.role = 0;
    this.newest = false;
    this.apply();
  }

  private query(pagina: number): DirectoryQuery {
    return { buscar: this.search.trim(), estado: this.status, rol: this.role, recientes: this.newest, pagina };
  }
}
