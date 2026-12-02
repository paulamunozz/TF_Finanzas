import { httpResource } from '@angular/common/http';
import { Injectable } from '@angular/core';

export interface OperationsOverview {
  indicadores: { usuarios: number; negocios: number; creditos: number; pendientes: number; vencidas: number };
  importes: { moneda: string; simbolo: string; pendiente: number; cobrado: number }[];
  cobros: { id: number; fecha: string; negocio: string; simbolo: string; importe: number }[];
}

export interface AdminUser {
  id: number;
  nombre: string;
  codigo: string;
  rol: number;
  activo: boolean;
  negocioId: number | null;
  acuerdos: number;
}

export interface AdminTerm {
  id: number;
  compra: number;
  num: number;
  vencimiento: string;
  fechaPago: string | null;
  cliente: string;
  negocio: string;
  simbolo: string;
  total: number;
  estado: 'pagada' | 'pendiente' | 'vencida';
}

interface Page<T> {
  items: T[];
  pagina: number;
  siguiente: boolean;
}

export interface DirectoryQuery {
  buscar: string;
  rol: number;
  estado: string;
  recientes: boolean;
  pagina: number;
}

@Injectable({ providedIn: 'root' })
export class AdminOperationsService {
  private readonly path = '/api/admin/operaciones';

  overview() {
    return httpResource<OperationsOverview>(() => this.path);
  }

  users(query: () => DirectoryQuery | undefined) {
    return httpResource<Page<AdminUser>>(() => {
      const params = query();
      return params && { url: this.path + '/usuarios', params: { ...params } };
    });
  }

  terms(query: () => DirectoryQuery | undefined) {
    return httpResource<Page<AdminTerm>>(() => {
      const values = query();
      if (!values) return undefined;
      const { buscar, estado, recientes, pagina } = values;
      return { url: this.path + '/cuotas', params: { buscar, estado, recientes, pagina } };
    });
  }
}
