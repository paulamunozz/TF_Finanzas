import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export interface SupportRequest {
  correo: string;
  asunto: string;
  mensaje: string;
}

interface SupportTicket extends SupportRequest {
  id: number;
  creadaEn: string;
}

export interface SupportInboxPage {
  items: SupportTicket[];
  siguiente: boolean;
}

@Injectable({ providedIn: 'root' })
export class SupportService {
  private readonly http = inject(HttpClient);

  submit(request: SupportRequest) {
    return this.http.post<{ id: number }>('/api/support', request);
  }

  inbox(pagina: number) {
    return this.http.get<SupportInboxPage>('/api/admin/support', { params: { pagina } });
  }
}
