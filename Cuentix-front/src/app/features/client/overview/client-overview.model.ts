export interface DueTerm {
  id: number;
  compraId: number;
  numero: number;
  tienda: string;
  vence: string;
  dias: number;
  importe: number;
}

export interface ClientCreditSummary {
  simbolo: string;
  creditosActivos: number;
  creditosCompletados: number;
  creditos: {
    id: number;
    tienda: string;
    montoOriginal: number | null;
    programado: number;
    programadoPagado: number;
    pendiente: number;
    cuotasTotales: number;
    cuotasPagadas: number;
    vencidas: number;
    proximaFecha: string | null;
  }[];
}

export function scheduledProgress(paid: number, scheduled: number): number {
  if (scheduled <= 0) return 0;
  if (paid >= scheduled) return 100;
  return Math.floor(Math.max(0, 1000 * paid / scheduled)) / 10;
}
