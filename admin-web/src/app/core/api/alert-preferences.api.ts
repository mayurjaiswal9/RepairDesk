import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface AlertCategoryPreference {
  key: string;
  label: string;
  description: string;
  mobilePush: boolean;
  sms: boolean;
}

export interface AlertPreferences {
  smsAvailable: boolean;
  categories: AlertCategoryPreference[];
}

@Injectable({ providedIn: 'root' })
export class AlertPreferencesApi {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiBaseUrl;

  get(): Observable<AlertPreferences> {
    return this.http.get<AlertPreferences>(`${this.base}/me/alert-preferences`);
  }

  save(categories: AlertCategoryPreference[]): Observable<AlertPreferences> {
    return this.http.put<AlertPreferences>(`${this.base}/me/alert-preferences`, {
      categories: categories.map((item) => ({
        key: item.key,
        mobilePush: item.mobilePush,
        sms: item.sms,
      })),
    });
  }
}
