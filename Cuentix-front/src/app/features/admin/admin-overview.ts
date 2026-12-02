import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { AdminOperationsService } from './admin-operations.service';

@Component({
  selector: 'app-admin-overview',
  imports: [DatePipe, DecimalPipe, RouterLink, MatButtonModule],
  templateUrl: './admin-overview.html',
  styleUrl: './admin-overview.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminOverview {
  protected readonly data = inject(AdminOperationsService).overview();
}
