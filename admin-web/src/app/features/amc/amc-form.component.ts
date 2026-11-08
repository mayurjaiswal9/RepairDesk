import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AmcApi, SaveAmcContract } from '../../core/api/amc.api';
import { mapHttpError } from '../../core/api/api-error';
import { CustomersApi } from '../../core/api/customers.api';
import { UserProfile } from '../../core/models/dashboard.models';

@Component({
  selector: 'app-amc-form',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './amc-form.component.html',
  styleUrl: './amc.shared.scss',
})
export class AmcFormComponent implements OnInit {
  private readonly api = inject(AmcApi);
  private readonly customers = inject(CustomersApi);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly contractId = signal<string | null>(null);
  readonly customer = signal<UserProfile | null>(null);
  readonly matches = signal<UserProfile[]>([]);
  readonly query = signal('');
  readonly saving = signal(false);
  readonly error = signal('');
  readonly reference = signal('');

  site = '';
  equipment = '';
  startsOn = '';
  endsOn = '';
  visitsIncluded = 4;
  visitsUsed = 0;
  labourCovered = true;
  partsCovered = false;

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    const customerId = this.route.snapshot.queryParamMap.get('customerId');
    if (id) {
      this.contractId.set(id);
      this.api.get(id).subscribe({
        next: (row) => {
          this.reference.set(row.referenceNumber);
          this.site = row.site;
          this.equipment = row.equipment;
          this.startsOn = row.startsOn;
          this.endsOn = row.endsOn;
          this.visitsIncluded = row.visitsIncluded;
          this.visitsUsed = row.visitsUsed;
          this.labourCovered = row.labourCovered;
          this.partsCovered = row.partsCovered;
          this.customer.set({
            id: row.customerId,
            username: '',
            mobile: '',
            name: row.customerName,
            role: 'CUSTOMER',
            status: 'ACTIVE',
            mustChangePassword: false,
          });
        },
        error: (err) => this.error.set(mapHttpError(err).message),
      });
      return;
    }
    if (customerId) this.selectId(customerId);
  }

  search(): void {
    const q = this.query().trim();
    if (q.length < 2) {
      this.error.set('Type at least two letters of the name or mobile.');
      return;
    }
    this.error.set('');
    this.customers.list(q).subscribe({
      next: (rows) => this.matches.set(rows),
      error: (err) => this.error.set(mapHttpError(err).message),
    });
  }

  select(person: UserProfile): void {
    this.customer.set(person);
    this.matches.set([]);
  }

  save(): void {
    const person = this.customer();
    if (!person) {
      this.error.set('Choose a customer.');
      return;
    }
    const body: SaveAmcContract = {
      customerId: person.id,
      site: this.site,
      equipment: this.equipment,
      startsOn: this.startsOn,
      endsOn: this.endsOn,
      visitsIncluded: Number(this.visitsIncluded),
      visitsUsed: Number(this.visitsUsed),
      labourCovered: this.labourCovered,
      partsCovered: this.partsCovered,
    };
    this.saving.set(true);
    this.error.set('');
    const id = this.contractId();
    const request = id ? this.api.update(id, body) : this.api.create(body);
    request.subscribe({
      next: (row) => void this.router.navigate(['/amc', row.id]),
      error: (err) => {
        this.error.set(mapHttpError(err).message);
        this.saving.set(false);
      },
    });
  }

  private selectId(id: string): void {
    this.customers.get(id).subscribe({
      next: (person) => this.customer.set(person),
      error: (err) => this.error.set(mapHttpError(err).message),
    });
  }
}
