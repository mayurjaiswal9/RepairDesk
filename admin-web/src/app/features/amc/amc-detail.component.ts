import { DestroyRef, Component, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AmcApi, AmcContract } from '../../core/api/amc.api';
import { mapHttpError } from '../../core/api/api-error';

@Component({
  selector: 'app-amc-detail',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './amc-detail.component.html',
  styleUrl: './amc.shared.scss',
})
export class AmcDetailComponent implements OnInit {
  private readonly api = inject(AmcApi);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly contract = signal<AmcContract | null>(null);
  readonly error = signal('');
  readonly busy = signal(false);
  note = '';
  startsOn = '';
  endsOn = '';
  visitsIncluded = 4;
  labourCovered = true;
  partsCovered = false;

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const id = params.get('id') ?? '';
      if (id) {
        this.load(id);
      }
    });
  }

  load(id: string): void {
    this.api.get(id).subscribe({
      next: (row) => {
        this.contract.set(row);
        this.note = row.renewalNote ?? '';
        const start = addDays(row.endsOn, 1);
        this.startsOn = start;
        this.endsOn = addYears(start, 1);
        this.visitsIncluded = row.visitsIncluded;
        this.labourCovered = row.labourCovered;
        this.partsCovered = row.partsCovered;
      },
      error: (err) => this.error.set(mapHttpError(err).message),
    });
  }

  quote(): void {
    const row = this.contract();
    if (!row) return;
    this.busy.set(true);
    this.api.quote(row.id, this.note).subscribe({
      next: (next) => this.after(next),
      error: (err) => this.fail(err),
    });
  }

  confirm(): void {
    const row = this.contract();
    if (!row) return;
    this.busy.set(true);
    this.api.confirm(row.id, {
      startsOn: this.startsOn,
      endsOn: this.endsOn,
      visitsIncluded: Number(this.visitsIncluded),
      labourCovered: this.labourCovered,
      partsCovered: this.partsCovered,
    }).subscribe({
      next: (next) => void this.router.navigate(['/amc', next.id]),
      error: (err) => this.fail(err),
    });
  }

  private after(next: AmcContract): void {
    this.contract.set(next);
    this.busy.set(false);
    this.error.set('');
  }

  private fail(err: unknown): void {
    this.error.set(mapHttpError(err).message);
    this.busy.set(false);
  }
}

function addDays(isoDate: string, days: number): string {
  const date = parseIso(isoDate);
  date.setDate(date.getDate() + days);
  return formatIso(date);
}

function addYears(isoDate: string, years: number): string {
  const date = parseIso(isoDate);
  date.setFullYear(date.getFullYear() + years);
  date.setDate(date.getDate() - 1);
  return formatIso(date);
}

function parseIso(isoDate: string): Date {
  const [year, month, day] = isoDate.split('-').map(Number);
  return new Date(year, month - 1, day);
}

function formatIso(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}
