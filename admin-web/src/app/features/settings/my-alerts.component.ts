import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { mapHttpError, MappedApiError } from '../../core/api/api-error';
import { AlertCategoryPreference, AlertPreferencesApi } from '../../core/api/alert-preferences.api';

type PageState = 'loading' | 'ready' | 'error' | 'forbidden';

/** Personal phone and SMS switches for the signed-in admin or staff member. */
@Component({
  selector: 'app-my-alerts',
  standalone: true,
  imports: [FormsModule, RouterLink, MatSlideToggleModule, MatSnackBarModule],
  templateUrl: './my-alerts.component.html',
  styleUrl: './my-alerts.component.scss',
})
export class MyAlertsComponent implements OnInit {
  private readonly api = inject(AlertPreferencesApi);
  private readonly snack = inject(MatSnackBar);

  readonly state = signal<PageState>('loading');
  readonly error = signal<MappedApiError | null>(null);
  readonly saving = signal(false);
  readonly smsAvailable = signal(false);
  readonly categories = signal<AlertCategoryPreference[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set('loading');
    this.api.get().subscribe({
      next: (prefs) => {
        this.smsAvailable.set(prefs.smsAvailable);
        this.categories.set(prefs.categories.map((item) => ({ ...item })));
        this.state.set('ready');
      },
      error: (err) => {
        const mapped = mapHttpError(err, "Couldn't load your alerts");
        this.error.set(mapped);
        this.state.set(mapped.status === 403 ? 'forbidden' : 'error');
      },
    });
  }

  save(): void {
    this.saving.set(true);
    this.api
      .save(this.categories())
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (prefs) => {
          this.categories.set(prefs.categories.map((item) => ({ ...item })));
          this.snack.open('Alert choices saved', undefined, { duration: 3000 });
        },
        error: (err) => {
          const mapped = mapHttpError(err, "Couldn't save your alerts");
          this.snack.open(mapped.message, undefined, { duration: 5000 });
        },
      });
  }
}
