import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface DeviceType {
  id: string;
  name: string;
}

export interface CustomerPortalSettings {
  serviceRequests: boolean;
  quotations: boolean;
  payments: boolean;
  feedback: boolean;
  liveTracking: boolean;
  jobStatus: boolean;
  technicianDetails: boolean;
  serviceHistory: boolean;
  amcVisible: boolean;
  notifyRequestConfirmation: boolean;
  notifyQuotationUpdates: boolean;
  notifyAppointmentConfirmation: boolean;
  notifyTechnicianOnTheWay: boolean;
  notifyJobCompletion: boolean;
  notifyInvoice: boolean;
  notifyAmcExpiry: boolean;
  notifyFeedbackRequest: boolean;
  deviceTypes: DeviceType[];
}

export type PortalSwitches = Omit<CustomerPortalSettings, 'deviceTypes'>;

export interface QuotationRequestRow {
  id: string;
  referenceNumber: string;
  customerName: string;
  deviceType: string;
  details: string | null;
  status: string;
  submittedAt: string;
}

@Injectable({ providedIn: 'root' })
export class CustomerPortalApi {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiBaseUrl;

  get(): Observable<CustomerPortalSettings> {
    return this.http.get<CustomerPortalSettings>(`${this.base}/settings/customer-portal`);
  }

  save(body: PortalSwitches): Observable<CustomerPortalSettings> {
    return this.http.put<CustomerPortalSettings>(`${this.base}/settings/customer-portal`, body);
  }

  addDeviceType(name: string): Observable<DeviceType> {
    return this.http.post<DeviceType>(`${this.base}/settings/customer-portal/device-types`, { name });
  }

  renameDeviceType(id: string, name: string): Observable<DeviceType> {
    return this.http.put<DeviceType>(`${this.base}/settings/customer-portal/device-types/${id}`, { name });
  }

  removeDeviceType(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/settings/customer-portal/device-types/${id}`);
  }

  quotations(): Observable<QuotationRequestRow[]> {
    return this.http.get<QuotationRequestRow[]>(`${this.base}/quotations`);
  }
}
