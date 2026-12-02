import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-access-assistance',
  imports: [RouterLink, MatButtonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Ayuda para ingresar</h1>
    <h2>Si usas Cuentix como cliente</h2>
    <p>Ingresa el DNI de ocho dígitos que usaste al registrarte. Si recuerdas tu contraseña, vuelve al inicio de sesión y usa Mostrar contraseña para verificarla. El restablecimiento automático aún no está disponible.</p>
    <h2>Si gestionas un negocio</h2>
    <p>Usa el RUC de once dígitos del negocio. Si olvidaste la contraseña, la persona que administra Cuentix para tu organización puede actualizar el acceso desde Negocios.</p>
    <a mat-flat-button routerLink="/auth/login">Volver a iniciar sesión</a>
  `,
})
export class AccessAssistance {}
