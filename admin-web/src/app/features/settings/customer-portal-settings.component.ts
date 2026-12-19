import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { mapHttpError, MappedApiError } from '../../core/api/api-error';
import {
  CustomerPortalApi,
  CustomerPortalSettings,
  DeviceType,
  PortalSwitches,
} from '../../core/api/customer-portal.api';
import { SessionService } from '../../core/auth/session.service';

type PageState = 'loading' | 'ready' | 'error' | 'forbidden';

interface SwitchRow {
  key: keyof PortalSwitches;
  label: string;
  description: string;
}

const ACTIONS: SwitchRow[] = [
  { key: 'serviceRequests', label: 'Service Requests', description: 'Allow customers to raise service requests' },
  { key: 'quotations', label: 'Request Quotation', description: 'Allow customers to request quotations' },
  { key: 'payments', label: 'Online Payments', description: 'Allow customers to make payments' },
  { key: 'feedback', label: 'Customer Feedback', description: 'Allow customers to submit feedback' },
];

const VISIBILITY: SwitchRow[] = [
  { key: 'liveTracking', label: 'Live Technician Tracking', description: 'Display technician live location' },
  { key: 'jobStatus', label: 'Job Status', description: 'Display service request status' },
  { key: 'technicianDetails', label: 'Technician Details', description: 'Display assigned technician details' },
  { key: 'serviceHistory', label: 'Service History', description: 'Display completed service visits in the customer app' },
  { key: 'amcVisible', label: 'AMC Management', description: 'Display AMC information and functionality' },
];

const NOTICES: SwitchRow[] = [
  { key: 'notifyRequestConfirmation', label: 'Service Request Confirmation', description: 'Tell the customer their request was received' },
  { key: 'notifyQuotationUpdates', label: 'Quotation Updates', description: 'Tell the customer when a quotation changes' },
  { key: 'notifyAppointmentConfirmation', label: 'Appointment Confirmation', description: 'Tell the customer when an appointment is booked, moved, or cancelled' },
  { key: 'notifyTechnicianOnTheWay', label: 'Technician On The Way', description: 'Tell the customer when travel to their job starts' },
  { key: 'notifyJobCompletion', label: 'Job Completion Notification', description: 'Tell the customer when the repair is complete' },
  { key: 'notifyInvoice', label: 'Invoice Notification', description: 'Tell the customer when an invoice is ready' },
  { key: 'notifyAmcExpiry', label: 'AMC Expiry Reminder', description: 'Tell the customer before annual maintenance ends' },
  { key: 'notifyFeedbackRequest', label: 'Customer Feedback Request', description: 'Ask the customer for feedback' },
];

@Component({
  selector: 'app-customer-portal-settings',
  standalone: true,
  imports: [RouterLink, FormsModule, MatSlideToggleModule, MatSnackBarModule],
  templateUrl: './customer-portal-settings.component.html',
  styleUrl: './customer-portal-settings.component.scss',
})
export class CustomerPortalSettingsComponent implements OnInit {
  private readonly api = inject(CustomerPortalApi);
  private readonly session = inject(SessionService);
  private readonly snack = inject(MatSnackBar);

  readonly actions = ACTIONS;
  readonly visibility = VISIBILITY;
  readonly notices = NOTICES;
  readonly state = signal<PageState>('loading');
  readonly error = signal<MappedApiError | null>(null);
  readonly saving = signal(false);
  readonly draft = signal<PortalSwitches | null>(null);
  readonly saved = signal<PortalSwitches | null>(null);
  readonly deviceTypes = signal<DeviceType[]>([]);
  readonly newType = signal('');
  readonly typeBusy = signal(false);
  readonly editing = signal<string | null>(null);
  readonly editName = signal('');

  readonly dirty = computed(() => {
    const current = this.draft();
    const baseline = this.saved();
    if (!current || !baseline) return false;
    return JSON.stringify(current) !== JSON.stringify(baseline);
  });

  readonly preview = computed(() => {
    const row = this.draft();
    if (!row) return [];
    const on = (key: keyof PortalSwitches, label: string) => (row[key] ? label : null);
    return [
      on('serviceRequests', 'New repair request'),
      on('quotations', 'Request quotation'),
      on('jobStatus', 'Job status'),
      on('technicianDetails', 'Technician name'),
      on('liveTracking', 'Live map'),
      on('serviceHistory', 'Service history'),
      on('amcVisible', 'Annual maintenance'),
    ].filter((item): item is string => item != null);
  });

  ngOnInit(): void {
    if (this.session.role() !== 'ADMIN') {
      this.state.set('forbidden');
      return;
    }
    this.load();
  }

  load(): void {
    this.state.set('loading');
    this.api.get().subscribe({
      next: (row) => this.apply(row),
      error: (err) => {
        this.error.set(mapHttpError(err));
        this.state.set('error');
      },
    });
  }

  setSwitch(key: keyof PortalSwitches, checked: boolean): void {
    const current = this.draft();
    if (!current) return;
    this.draft.set({ ...current, [key]: checked });
  }

  save(): void {
    const current = this.draft();
    if (!current || this.saving()) return;
    this.saving.set(true);
    this.api
      .save(current)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (row) => {
          this.apply(row);
          this.snack.open('Customer app settings saved', undefined, { duration: 4000 });
        },
        error: (err) => {
          const mapped = mapHttpError(err);
          this.error.set(mapped);
          this.snack.open(mapped.message, undefined, { duration: 5000 });
        },
      });
  }

  addType(): void {
    const name = this.newType().trim();
    if (!name || this.typeBusy()) return;
    this.typeBusy.set(true);
    this.api
      .addDeviceType(name)
      .pipe(finalize(() => this.typeBusy.set(false)))
      .subscribe({
        next: (row) => {
          this.deviceTypes.update((list) => [...list, row].sort((a, b) => a.name.localeCompare(b.name)));
          this.newType.set('');
        },
        error: (err) => this.snack.open(mapHttpError(err).message, undefined, { duration: 5000 }),
      });
  }

  startEdit(row: DeviceType): void {
    this.editing.set(row.id);
    this.editName.set(row.name);
  }

  saveEdit(row: DeviceType): void {
    const name = this.editName().trim();
    if (!name || this.typeBusy()) return;
    this.typeBusy.set(true);
    this.api
      .renameDeviceType(row.id, name)
      .pipe(finalize(() => this.typeBusy.set(false)))
      .subscribe({
        next: (updated) => {
          this.deviceTypes.update((list) =>
            list.map((item) => (item.id === updated.id ? updated : item)).sort((a, b) => a.name.localeCompare(b.name)),
          );
          this.editing.set(null);
        },
        error: (err) => this.snack.open(mapHttpError(err).message, undefined, { duration: 5000 }),
      });
  }

  removeType(row: DeviceType): void {
    if (this.typeBusy()) return;
    this.typeBusy.set(true);
    this.api
      .removeDeviceType(row.id)
      .pipe(finalize(() => this.typeBusy.set(false)))
      .subscribe({
        next: () => this.deviceTypes.update((list) => list.filter((item) => item.id !== row.id)),
        error: (err) => this.snack.open(mapHttpError(err).message, undefined, { duration: 5000 }),
      });
  }

  private apply(row: CustomerPortalSettings): void {
    const switches = this.switchesOf(row);
    this.saved.set(switches);
    this.draft.set(switches);
    this.deviceTypes.set([...row.deviceTypes].sort((a, b) => a.name.localeCompare(b.name)));
    this.error.set(null);
    this.state.set('ready');
  }

  private switchesOf(row: CustomerPortalSettings): PortalSwitches {
    const { deviceTypes: _types, ...switches } = row;
    return switches;
  }
}
