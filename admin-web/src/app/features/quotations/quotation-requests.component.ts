import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CustomerPortalApi, QuotationRequestRow } from '../../core/api/customer-portal.api';
import { mapHttpError, MappedApiError } from '../../core/api/api-error';

type PageState = 'loading' | 'ready' | 'error';

@Component({
  selector: 'app-quotation-requests',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './quotation-requests.component.html',
  styleUrl: './quotation-requests.component.scss',
})
export class QuotationRequestsComponent implements OnInit {
  private readonly api = inject(CustomerPortalApi);

  readonly state = signal<PageState>('loading');
  readonly error = signal<MappedApiError | null>(null);
  readonly rows = signal<QuotationRequestRow[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.state.set('loading');
    this.api.quotations().subscribe({
      next: (rows) => {
        this.rows.set(rows);
        this.state.set('ready');
      },
      error: (err) => {
        this.error.set(mapHttpError(err));
        this.state.set('error');
      },
    });
  }
}
