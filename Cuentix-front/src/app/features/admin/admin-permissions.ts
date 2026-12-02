import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-admin-permissions',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="work-heading"><div><h1>Roles y permisos</h1><p>Consulta las capacidades asignadas a cada perfil en Cuentix.</p></div></header>
    <section class="work-surface">
      <div class="work-scroll" tabindex="0" role="region" aria-label="Matriz de permisos">
        <table class="data-table">
          <thead><tr><th>Capacidad</th><th>Administrador</th><th>Comercio</th><th>Cliente</th></tr></thead>
          <tbody>@for (row of permissions; track row[0]) {
            <tr>@for (cell of row; track $index) {
              @if ($first) { <th scope="row">{{ cell }}</th> } @else { <td>{{ cell }}</td> }
            }</tr>
          }</tbody>
        </table>
      </div>
    </section>
  `,
})
export class AdminPermissions {
  protected readonly permissions = [
    ['Administrar negocios', 'Sí', 'Sin acceso', 'Sin acceso'],
    ['Consultar usuarios y cartera general', 'Sí', 'Sin acceso', 'Sin acceso'],
    ['Gestionar catálogo y cuentas a crédito', 'Cartera de consulta', 'De su negocio', 'Sin acceso'],
    ['Registrar compras y cobros', 'Sin registro en este panel', 'De su negocio', 'Sin acceso'],
    ['Consultar compras, acuerdos y cuotas', 'Cartera general', 'De su negocio', 'Solo los propios'],
    ['Responder solicitudes de soporte', 'Sí', 'Sin acceso', 'Sin acceso'],
  ];
}
