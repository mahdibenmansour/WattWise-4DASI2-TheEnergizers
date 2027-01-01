import { HttpClient, httpResource } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { HouseholdContext } from '../../core/household-context';
import { Page } from '../../core/page';

export interface Consumption {
  id: number;
  meterId: number;
  periodStart: string;
  periodEnd: string;
  consumedKWh: number;
  complete: boolean;
}

export interface Comparison {
  consumedKWh: number;
  previousPeriod: string;
  previousKWh: number | null;
  differenceKWh: number | null;
  changePercent: number | null;
  complete: boolean;
}

export interface Bill {
  id: number;
  consumptionRecordId: number;
  consumedKWh: number;
  energyCost: number;
  fixedFee: number;
  taxes: number;
  totalAmount: number;
  tiers: { tierOrder: number; kWh: number; cost: number }[];
  tariffPlan: string;
}

export interface Forecast {
  basedOnMonths: number;
  predictedKWh: number;
  predictedBill: number | null;
  confidenceLevel: number;
  meters: { meterId: number; period: string }[];
  metersWithoutHistory: number[];
}

export type ReadingSource = 'MANUAL' | 'IMPORTED';

export interface Reading {
  id: number;
  meterId: number;
  readingValueKWh: number;
  readingDate: string;
  source: ReadingSource;
}

/** Consumption, bills and readings of the chosen household (MS2). Lists are newest first. */
@Injectable({ providedIn: 'root' })
export class ConsumptionApi {
  private readonly http = inject(HttpClient);
  private readonly household = inject(HouseholdContext);

  // Call these in a component: they reload by themselves when the household or the month changes.

  monthly() {
    return httpResource<Page<Consumption>>(() => `/api/v1/consumption/history/${this.household.id()}?size=100`);
  }

  comparison(month: () => string | undefined) {
    return httpResource<Comparison>(() =>
      month() ? `/api/v1/consumption/compare/${this.household.id()}?period=${month()}` : undefined);
  }

  forecast() {
    return httpResource<Forecast>(() => `/api/v1/consumption/forecast/${this.household.id()}`);
  }

  bills() {
    return httpResource<Page<Bill>>(() => `/api/v1/bills/${this.household.id()}?size=100`);
  }

  readings() {
    return httpResource<Page<Reading>>(() => `/api/v1/consumption/readings/${this.household.id()}?size=100`);
  }

  estimateBill(consumptionRecordId: number) {
    return this.http.post<Bill>('/api/v1/bills/estimates', { consumptionRecordId });
  }

  recordReading(reading: Omit<Reading, 'id'>) {
    return this.http.post<{ updatedConsumption: Consumption[] }>('/api/v1/consumption/readings', {
      householdId: this.household.id(),
      ...reading,
    });
  }
}
