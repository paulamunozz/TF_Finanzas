import { Routes } from '@angular/router';
import { sessionGuard } from '../../core/services/session.guard';
import { AdminShell } from './admin-shell';

export const ADMIN_ROUTES: Routes = [{
  path: '', component: AdminShell, canActivate: [sessionGuard], data: { roles: [1] },
  children: [
    { path: '', loadComponent: () => import('./admin-overview').then(m => m.AdminOverview) },
    { path: 'cartera', data: { directory: 'terms' }, loadComponent: () => import('./admin-directory').then(m => m.AdminDirectory) },
    { path: 'usuarios', data: { directory: 'users' }, loadComponent: () => import('./admin-directory').then(m => m.AdminDirectory) },
    { path: 'negocios', loadComponent: () => import('./business-admin').then(m => m.BusinessAdmin) },
    { path: 'permisos', loadComponent: () => import('./admin-permissions').then(m => m.AdminPermissions) },
    { path: 'soporte', loadComponent: () => import('../support/support-inbox').then(m => m.SupportInbox) },
  ],
}];
