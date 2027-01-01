import { HttpClient, httpResource } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { HouseholdContext } from '../../core/household-context';

export type MeterType = 'SINGLE_PHASE' | 'THREE_PHASE';

export interface MeterChange {
  meterType: MeterType;
  subscribedPower: number;
  installedAt: string | null;
}

export interface Meter extends MeterChange {
  id: number;
  householdId: number;
  meterNumber: string;
  status: 'ACTIVE' | 'INACTIVE';
}

/** Meters of the chosen household (MS1). */
@Injectable({ providedIn: 'root' })
export class MetersApi {
  private readonly http = inject(HttpClient);
  private readonly household = inject(HouseholdContext);

  /** Call it in a component: it reloads by itself when the household changes. */
  list() {
    return httpResource<Meter[]>(() => this.url());
  }

  register(meter: MeterChange & { meterNumber: string }) {
    return this.http.post<Meter>(this.url(), meter);
  }

  update(id: number, change: MeterChange) {
    return this.http.put<Meter>(`${this.url()}/${id}`, change);
  }

  deactivate(id: number) {
    return this.http.patch<void>(`${this.url()}/${id}/deactivate`, null);
  }

  private url() {
    return `/api/v1/households/${this.household.id()}/meters`;
  }
}
