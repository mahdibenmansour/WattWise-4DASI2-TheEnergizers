import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { concat } from 'rxjs';
import { errorMessage } from '../../core/error-message';
import { HouseholdContext } from '../../core/household-context';
import { MetersApi } from '../household/meters.api';
import { ConsumptionApi } from './consumption.api';

const TIER_COLORS = ['#17705f', '#2a5bd7', '#f2a900', '#b45309', '#a3261b'];

@Component({
  selector: 'app-consumption-page',
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink],
  templateUrl: './consumption-page.html',
  styleUrl: './consumption-page.css',
})
export class ConsumptionPage {
  private readonly api = inject(ConsumptionApi);
  protected readonly household = inject(HouseholdContext);
  protected readonly errorMessage = errorMessage;

  protected readonly monthly = this.api.monthly();
  protected readonly bills = this.api.bills();
  protected readonly readings = this.api.readings();
  protected readonly forecast = this.api.forecast();
  private readonly meters = inject(MetersApi).list();

  /** Measured months, newest first, like "2026-10". */
  protected readonly months = computed(() =>
    this.monthly.hasValue() ? [...new Set(this.monthly.value().content.map((r) => r.periodStart.slice(0, 7)))] : []);
  protected readonly month = linkedSignal<string | undefined>(() => this.months()[0]);
  protected readonly comparison = this.api.comparison(this.month);

  private readonly records = computed(() =>
    this.monthly.hasValue() ? this.monthly.value().content.filter((r) => r.periodStart.startsWith(this.month() ?? '-')) : []);

  /** STEG bills each meter separately. A bill made before the last correction of the consumption is ignored. */
  protected readonly lines = computed(() => {
    const bills = this.bills.hasValue() ? this.bills.value().content : [];
    return this.records().map((record) => ({
      record,
      bill: bills.find((b) => b.consumptionRecordId === record.id && b.consumedKWh === record.consumedKWh),
    }));
  });
  protected readonly missingBills = computed(() => this.lines().filter((l) => !l.bill));
  protected readonly total = computed(() => this.lines().reduce((sum, l) => sum + (l.bill?.totalAmount ?? 0), 0));

  /** Only for a month measured from the first to the last day. */
  protected readonly dailyAverage = computed(() => {
    const month = this.month();
    if (!month || !this.comparison.hasValue() || this.records().some((r) => !r.complete)) return null;
    const [year, number] = month.split('-').map(Number);
    return this.comparison.value().consumedKWh / new Date(year, number, 0).getDate();
  });

  /** Readings with the kWh used since the previous reading of the same meter. */
  protected readonly readingRows = computed(() => {
    const readings = this.readings.hasValue() ? this.readings.value().content : [];
    return readings.map((reading, i) => {
      const previous = readings.slice(i + 1).find((r) => r.meterId === reading.meterId);
      return { ...reading, used: previous ? reading.readingValueKWh - previous.readingValueKWh : null };
    });
  });

  protected readonly estimating = signal(false);
  protected readonly billError = signal('');

  protected estimateBills() {
    this.estimating.set(true);
    this.billError.set('');
    const done = () => {
      this.estimating.set(false);
      this.bills.reload();
    };
    concat(...this.missingBills().map((l) => this.api.estimateBill(l.record.id))).subscribe({
      complete: done,
      error: (e) => {
        this.billError.set(errorMessage(e));
        done();
      },
    });
  }

  protected meterName(id: number): string {
    const meter = this.meters.hasValue() ? this.meters.value().find((m) => m.id === id) : undefined;
    return meter?.meterNumber ?? `no. ${id}`;
  }

  protected color(tier: number) {
    return TIER_COLORS[(tier - 1) % TIER_COLORS.length];
  }
}
