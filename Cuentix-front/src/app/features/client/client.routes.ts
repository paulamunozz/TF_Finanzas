import { PREVIEW_WITHOUT_LOGIN } from '../../core/config/auth-preview.config';
import { Routes } from '@angular/router';
import { sessionGuard } from '../../core/services/session.guard';
export const CLIENT_ROUTES: Routes = [
  {
    path: '',
    canActivate: PREVIEW_WITHOUT_LOGIN ? [] : [sessionGuard],
    data: { roles: [2] },
    loadComponent: () => import('./panel-cliente/panel-cliente').then((m) => m.PanelCliente),
    children: [
      { path: '', redirectTo: 'inicio', pathMatch: 'full' },
      { path: 'inicio', loadComponent: () => import('./overview/client-overview').then(m => m.ClientOverview) },
      { path: 'pagos', loadComponent: () => import('./payments/client-payment-history').then(m => m.ClientPaymentHistory) },
      { path: 'reporte', loadComponent: () => import('./reporte/reporte').then((m) => m.Reporte) },
      {
        path: 'reporte/detalle/:purchaseId',
        loadComponent: () =>
          import('./detalle-reporte/detalle-reporte').then((m) => m.DetalleReporte),
      },
      {
        path: 'reporte/detalle/:purchaseId/cuota/:installmentId',
        loadComponent: () => import('./detalle-cuota/detalle-cuota').then((m) => m.DetalleCuota),
      },
      {
        path: 'acuerdos/:accountId',
        loadComponent: () => import('./acuerdos/acuerdo-detail').then((m) => m.AcuerdoDetail),
      },
      {
        path: 'acuerdos',
        loadComponent: () => import('./acuerdos/acuerdos').then((m) => m.Acuerdos),
      },
      { path: 'perfil', loadComponent: () => import('./perfil/perfil').then((m) => m.Perfil) },
      {
        path: 'perfil/editar',
        loadComponent: () => import('./editar-perfil/editar-perfil').then((m) => m.EditarPerfil),
      },
    ],
  },
];
