import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { SupportInboxPage, SupportService } from './support.service';

@Component({
  selector: 'app-support-inbox',
  imports: [DatePipe, RouterLink, MatButtonModule, PageHeader],
  templateUrl: './support-inbox.html',
  styleUrl: './support.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SupportInbox {
  private readonly support = inject(SupportService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly data = signal<SupportInboxPage | null>(null);
  protected readonly page = signal(0);
  protected readonly loading = signal(false);
  protected readonly failed = signal(false);

  constructor() {
    this.load(0);
  }

  protected replyLink(email: string) {
    return 'mailto:' + encodeURIComponent(email).replaceAll('%40', '@');
  }

  protected load(page: number) {
    if (this.loading()) return;
    this.loading.set(true);
    this.failed.set(false);
    this.support.inbox(page).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: data => {
        this.data.set(data);
        this.page.set(page);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}
