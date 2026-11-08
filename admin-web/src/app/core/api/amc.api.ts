import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface AmcFeature {
  enabled: boolean;
}

export interface AmcContract {
  id: string;
  referenceNumber: string;
  customerId: string;
  customerName: string;
  site: string;
  equipment: string;
  startsOn: string;
  endsOn: string;
  visitsIncluded: number;
  visitsUsed: number;
  labourCovered: boolean;
  partsCovered: boolean;
  stage: string;
  stageLabel: string;
  renewalNote?: string | null;
  renewalRequestedAt?: string | null;
  previousContractId?: string | null;
  supersededById?: string | null;
}

export interface AmcList {
  enabled: boolean;
  contracts: AmcContract[];
}

export interface SaveAmcContract {
  customerId: string;
  site: string;
  equipment: string;
  startsOn: string;
  endsOn: string;
  visitsIncluded: number;
  visitsUsed: number;
  labourCovered: boolean;
  partsCovered: boolean;
}

export interface ConfirmRenewal {
  startsOn: string;
  endsOn: string;
  visitsIncluded: number;
  labourCovered: boolean;
  partsCovered: boolean;
}

export const AMC_STAGES: { key: string; label: string }[] = [
  { key: '', label: 'All' },
  { key: 'EXPIRING', label: 'Expiring' },
  { key: 'RENEWAL_REQUESTED', label: 'Renewal requested' },
  { key: 'QUOTED', label: 'Quoted' },
  { key: 'ACCEPTED', label: 'Accepted' },
  { key: 'ACTIVE', label: 'Active' },
  { key: 'LAPSED', label: 'Lapsed' },
  { key: 'RENEWED', label: 'Renewed' },
];

@Injectable({ providedIn: 'root' })
export class AmcApi {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiBaseUrl;

  feature(): Observable<AmcFeature> {
    return this.http.get<AmcFeature>(`${this.base}/settings/amc`);
  }

  setFeature(enabled: boolean): Observable<AmcFeature> {
    return this.http.put<AmcFeature>(`${this.base}/settings/amc`, { enabled });
  }

  list(stage?: string, customerId?: string): Observable<AmcList> {
    let params = new HttpParams();
    if (stage) params = params.set('stage', stage);
    if (customerId) params = params.set('customerId', customerId);
    return this.http.get<AmcList>(`${this.base}/amc/contracts`, { params });
  }

  get(id: string): Observable<AmcContract> {
    return this.http.get<AmcContract>(`${this.base}/amc/contracts/${id}`);
  }

  create(body: SaveAmcContract): Observable<AmcContract> {
    return this.http.post<AmcContract>(`${this.base}/amc/contracts`, body);
  }

  update(id: string, body: SaveAmcContract): Observable<AmcContract> {
    return this.http.put<AmcContract>(`${this.base}/amc/contracts/${id}`, body);
  }

  quote(id: string, note?: string): Observable<AmcContract> {
    return this.http.post<AmcContract>(`${this.base}/amc/contracts/${id}/quote`, { note: note ?? '' });
  }

  confirm(id: string, body: ConfirmRenewal): Observable<AmcContract> {
    return this.http.post<AmcContract>(`${this.base}/amc/contracts/${id}/confirm`, body);
  }
}
