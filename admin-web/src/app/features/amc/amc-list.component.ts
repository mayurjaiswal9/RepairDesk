import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AmcApi, AmcContract, AMC_STAGES } from '../../core/api/amc.api';
import { mapHttpError } from '../../core/api/api-error';
import { SessionService } from '../../core/auth/session.service';

@Component({
  selector: 'app-amc-list',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './amc-list.component.html',
  styleUrl: './amc.shared.scss',
})
export class AmcListComponent implements OnInit {
  private readonly api = inject(AmcApi);
  private readonly session = inject(SessionService);

  readonly stages = AMC_STAGES;
  readonly isAdmin = this.session.role() === 'ADMIN';
  readonly stage = signal('');
  readonly enabled = signal(true);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly contracts = signal<AmcContract[]>([]);

  ngOnInit(): void {
    this.load();
  }

  setStage(key: string): void {
    this.stage.set(key);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.list(this.stage() || undefined).subscribe({
      next: (page) => {
        this.enabled.set(page.enabled);
        this.contracts.set(page.contracts);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(mapHttpError(err).message);
        this.loading.set(false);
      },
    });
  }
}
