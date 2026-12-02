import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { AuthService, homeForRole, UsuarioRespuesta } from '../../core/services/auth.service';
import { FieldHelp } from '../../shared/ui/field-help/field-help';
import { HelpAssistant } from './help-assistant';
import { SupportRequest, SupportService } from './support.service';

const requiredMessage: Record<keyof SupportRequest, string> = {
  correo: 'Ingresa tu correo de contacto.',
  asunto: 'Escribe un asunto para la solicitud.',
  mensaje: 'Describe lo que ocurrió.',
};

@Component({
  selector: 'app-help-page',
  imports: [RouterLink, ReactiveFormsModule, MatButtonModule, FieldHelp, HelpAssistant],
  templateUrl: './help-page.html',
  styleUrl: './help-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HelpPage {
  private readonly support = inject(SupportService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly user = signal<UsuarioRespuesta | null>(null);
  protected readonly checkingSession = signal(true);
  protected readonly sessionUnavailable = signal(false);
  protected readonly signedIn = computed(() => this.user() !== null);
  protected readonly back = computed(() => homeForRole(this.user()?.rolId ?? null));
  protected readonly form = inject(FormBuilder).nonNullable.group({
    correo: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    asunto: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)]],
    mensaje: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(2000)]],
  });
  protected readonly sending = signal(false);
  protected readonly ticketId = signal<number | null>(null);
  protected readonly error = signal('');

  constructor() {
    inject(AuthService).recuperar().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: user => {
        this.user.set(user);
        this.checkingSession.set(false);
      },
      error: response => {
        this.sessionUnavailable.set(response.status !== 401);
        this.checkingSession.set(false);
      },
    });
  }

  protected fieldError(field: keyof SupportRequest): string | null {
    const control = this.form.controls[field];
    if (!control.touched || control.valid) return null;
    return control.hasError('email') ? 'Ingresa un correo válido.' : requiredMessage[field];
  }

  protected submit() {
    if (this.sending() || !this.signedIn()) return;
    this.form.markAllAsTouched();
    this.error.set('');
    this.ticketId.set(null);
    if (this.form.invalid) {
      return;
    }

    const { correo, asunto, mensaje } = this.form.getRawValue();
    this.sending.set(true);
    this.support
      .submit({ correo: correo.trim(), asunto: asunto.trim(), mensaje: mensaje.trim() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ticket => {
          this.form.reset();
          this.ticketId.set(ticket.id);
          this.sending.set(false);
        },
        error: response => {
          if (response.status === 401) this.user.set(null);
          this.error.set(response.error?.message ?? 'No se pudo enviar la solicitud. Intenta de nuevo.');
          this.sending.set(false);
        },
      });
  }
}
