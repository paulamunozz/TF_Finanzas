import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-admin-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, MatButtonModule],
  templateUrl: './admin-shell.html',
  styleUrl: './admin-shell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminShell {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly error = signal('');
  protected readonly sections = [
    { title: 'Operaciones', path: '/admin' },
    { title: 'Cartera', path: '/admin/cartera' },
    { title: 'Usuarios', path: '/admin/usuarios' },
    { title: 'Negocios', path: '/admin/negocios' },
    { title: 'Roles y permisos', path: '/admin/permisos' },
    { title: 'Solicitudes de soporte', path: '/admin/soporte' },
  ];

  protected logout() {
    this.auth.logout().subscribe({
      next: () => this.router.navigate(['/auth/login']),
      error: () => this.error.set('No se pudo cerrar la sesión. Intenta de nuevo.'),
    });
  }
}
