import { Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { JobsApi } from '../../core/api/jobs.api';
import { OPEN_JOB_STATUSES } from '../../core/india-date';

@Component({
  selector: 'app-open-jobs-banner',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './open-jobs-banner.component.html',
  styleUrl: './open-jobs-banner.component.scss',
})
export class OpenJobsBannerComponent {
  private readonly api = inject(JobsApi);

  /** Bump this to reload the warning after a manual refresh. */
  readonly refreshToken = input(0);

  readonly count = signal(0);
  readonly through = signal<string | null>(null);

  constructor() {
    effect(() => {
      this.refreshToken();
      this.api.carryover().subscribe({
        next: (body) => {
          this.count.set(body.count ?? 0);
          this.through.set(body.through ?? null);
        },
        error: () => {
          this.count.set(0);
          this.through.set(null);
        },
      });
    });
  }

  line(): string {
    const count = this.count();
    const jobs = count === 1 ? 'job is' : 'jobs are';
    return `${count} ${jobs} still open and older than 5 days`;
  }

  showQuery(): Record<string, string | number> {
    return {
      status: OPEN_JOB_STATUSES,
      from: '2024-01-01',
      to: this.through() ?? '',
      page: 0,
      size: 20,
      sort: 'updatedAt,desc',
    };
  }
}
