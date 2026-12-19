import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { CustomersApi, CreateCustomerBody } from '../../core/api/customers.api';
import { LocationApi, PickedPlace } from '../../core/api/location.api';
import { mapHttpError } from '../../core/api/api-error';
import { SessionService } from '../../core/auth/session.service';
import { addIndiaDays, indiaToday } from '../../core/india-date';
import { MapPin, PinMapComponent } from '../../core/maps/pin-map.component';
import { ServiceLocation } from '../../core/models/request.models';
import { PlaceAssistComponent } from '../location/place-assist.component';

const MOBILE_PATTERN = /^\+?[0-9 \-]{8,15}$/;

@Component({
  selector: 'app-create-customer',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatSnackBarModule,
    PinMapComponent,
    PlaceAssistComponent,
  ],
  templateUrl: './create-customer.component.html',
  styleUrl: './create-customer.component.scss',
})
export class CreateCustomerComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly customers = inject(CustomersApi);
  private readonly locationApi = inject(LocationApi);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly snack = inject(MatSnackBar);

  readonly allowed = signal(false);
  readonly submitting = signal(false);
  readonly findingPin = signal(false);
  readonly formError = signal('');
  readonly existingCustomerId = signal<string | null>(null);
  readonly pinLat = signal<number | null>(null);
  readonly pinLng = signal<number | null>(null);
  readonly pinSource = signal<'GEOCODED' | 'MANUAL_PIN' | 'CUSTOMER_LINK' | null>(null);
  readonly addressPins = computed<MapPin[]>(() => {
    const lat = this.pinLat();
    const lng = this.pinLng();
    if (lat == null || lng == null) return [];
    return [{ id: 'new', latitude: lat, longitude: lng, title: 'Service address', kind: 'job' }];
  });

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    mobile: ['', [Validators.required, Validators.pattern(MOBILE_PATTERN)]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]],
    serviceAddress: [''],
    serviceLandmark: [''],
    serviceCity: [''],
    servicePincode: ['', Validators.pattern(/^$|^[1-9][0-9]{5}$/)],
    addAmc: [false],
    site: [''],
    equipment: [''],
    startsOn: [''],
    endsOn: [''],
    visitsIncluded: [4],
    visitsUsed: [0],
    labourCovered: [true],
    partsCovered: [false],
  });

  ngOnInit(): void {
    const role = this.session.role();
    this.allowed.set(role === 'ADMIN' || role === 'STAFF');
  }

  onAmcToggle(event: Event): void {
    if (!(event.target as HTMLInputElement).checked) return;
    const start = indiaToday();
    if (!this.form.controls.startsOn.value) this.form.controls.startsOn.setValue(start);
    if (!this.form.controls.endsOn.value) this.form.controls.endsOn.setValue(addIndiaDays(start, 365));
    if (!this.form.controls.site.value.trim()) {
      const address = this.form.controls.serviceAddress.value.trim();
      if (address) this.form.controls.site.setValue(address);
    }
  }

  applyPickedPlace(place: PickedPlace): void {
    this.pinLat.set(place.latitude);
    this.pinLng.set(place.longitude);
    this.pinSource.set(place.pinSource);
    if (place.addressLine.trim()) {
      this.form.controls.serviceAddress.setValue(place.addressLine.trim());
    }
    this.formError.set('');
  }

  findAddress(): void {
    const v = this.form.getRawValue();
    const query = [v.serviceAddress, v.serviceLandmark, v.serviceCity, v.servicePincode]
      .map((part) => part.trim())
      .filter(Boolean)
      .join(', ');
    if (!query) {
      this.formError.set('Type an address, area, or PIN code first.');
      return;
    }
    if (v.servicePincode.trim() && this.form.controls.servicePincode.invalid) {
      this.formError.set('Enter a 6-digit PIN code, or leave it blank.');
      return;
    }
    this.findingPin.set(true);
    this.formError.set('');
    this.locationApi.geocode(query).subscribe({
      next: (hit) => {
        this.pinLat.set(hit.latitude);
        this.pinLng.set(hit.longitude);
        this.pinSource.set('GEOCODED');
        this.findingPin.set(false);
      },
      error: (err) => {
        this.findingPin.set(false);
        this.formError.set(mapHttpError(err).message);
      },
    });
  }

  moveNewPin(point: { latitude: number; longitude: number }): void {
    this.pinLat.set(point.latitude);
    this.pinLng.set(point.longitude);
    this.pinSource.set('MANUAL_PIN');
  }

  submit(): void {
    if (this.submitting()) return;
    this.form.markAllAsTouched();
    this.existingCustomerId.set(null);
    const v = this.form.getRawValue();
    if (
      this.form.controls.name.invalid ||
      this.form.controls.username.invalid ||
      this.form.controls.mobile.invalid ||
      this.form.controls.password.invalid
    ) {
      this.formError.set(
        'Enter a name, a username of at least 3 characters, a mobile number, and a password of at least 8 characters.',
      );
      return;
    }
    if (v.servicePincode.trim() && this.form.controls.servicePincode.invalid) {
      this.formError.set('Enter a 6-digit PIN code, or leave it blank.');
      return;
    }
    const body: CreateCustomerBody = {
      name: v.name.trim(),
      username: v.username.trim(),
      mobile: v.mobile.trim(),
      password: v.password,
    };
    const location = this.serviceLocation();
    if (location) body.serviceLocation = location;
    if (v.addAmc) {
      const included = Number(v.visitsIncluded);
      const used = Number(v.visitsUsed);
      if (
        !v.site.trim() ||
        !v.equipment.trim() ||
        !v.startsOn ||
        !v.endsOn ||
        v.endsOn < v.startsOn ||
        !Number.isFinite(included) ||
        !Number.isFinite(used) ||
        included < 0 ||
        included > 366 ||
        used < 0 ||
        used > included
      ) {
        this.formError.set(
          'Enter the site, equipment, and dates. The end date cannot be before the start, and visits used cannot exceed visits included.',
        );
        return;
      }
      body.amc = {
        site: v.site.trim(),
        equipment: v.equipment.trim(),
        startsOn: v.startsOn,
        endsOn: v.endsOn,
        visitsIncluded: included,
        visitsUsed: used,
        labourCovered: v.labourCovered,
        partsCovered: v.partsCovered,
      };
    }
    this.submitting.set(true);
    this.formError.set('');
    this.customers.create(body).subscribe({
      next: (res) => {
        const usernameNote =
          res.username !== v.username.trim() ? ` Sign-in username is ${res.username}.` : '';
        if (res.amcReferenceNumber) {
          this.snack.open(
            `${res.name} was created.${usernameNote} ${res.amcReferenceNumber} is on AMC.`,
            undefined,
            { duration: 6000 },
          );
          void this.router.navigate(['/amc']);
          return;
        }
        this.snack.open(`${res.name} was created.${usernameNote} No contract was added.`, undefined, {
          duration: 5000,
        });
        void this.router.navigate(['/customers', res.id]);
      },
      error: (err) => {
        this.submitting.set(false);
        const mapped = mapHttpError(err);
        const fields = Object.values(mapped.fieldErrors).filter(Boolean);
        this.formError.set(fields.length ? fields.join(' ') : mapped.message);
        this.existingCustomerId.set(mapped.existingCustomerId ?? null);
      },
    });
  }

  private serviceLocation(): ServiceLocation | undefined {
    const v = this.form.getRawValue();
    const addressLine = v.serviceAddress.trim();
    const landmark = v.serviceLandmark.trim();
    const city = v.serviceCity.trim();
    const pincode = v.servicePincode.trim();
    const latitude = this.pinLat();
    const longitude = this.pinLng();
    if (!addressLine && !landmark && !city && !pincode && latitude == null) return undefined;
    return {
      ...(addressLine ? { addressLine } : {}),
      ...(landmark ? { landmark } : {}),
      ...(city ? { city } : {}),
      ...(pincode ? { pincode } : {}),
      ...(latitude != null && longitude != null
        ? { latitude, longitude, pinSource: this.pinSource() ?? 'MANUAL_PIN' }
        : {}),
    };
  }
}
