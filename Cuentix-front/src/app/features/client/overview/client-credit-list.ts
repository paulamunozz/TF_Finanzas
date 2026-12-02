import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ClientCreditSummary, scheduledProgress } from './client-overview.model';

@Component({
  selector: 'app-client-credit-list',
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './client-credit-list.html',
  styleUrl: './client-credit-list.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ClientCreditList {
  readonly summary = input.required<ClientCreditSummary>();
  protected readonly progress = scheduledProgress;
}
