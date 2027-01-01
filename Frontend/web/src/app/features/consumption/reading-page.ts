import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/error-message';
import { HouseholdContext } from '../../core/household-context';
import { MetersApi } from '../household/meters.api';
import { ConsumptionApi, ReadingSource } from './consumption.api';

@Component({
  selector: 'app-reading-page',
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink],
  templateUrl: './reading-page.html',
  styleUrl: './reading-page.css',
})
export class ReadingPage {
  private readonly api = inject(ConsumptionApi);
  protected readonly household = inject(HouseholdContext);
  protected readonly today = new Date().toLocaleDateString('en-CA');

  private readonly registered = inject(MetersApi).list();
  private readonly readings = this.api.readings();

  /** Active meters of MS1. If MS1 is down, the meters that already have readings. */
  protected readonly meters = computed(() => {
    if (this.registered.hasValue()) {
      return this.registered.value().filter((m) => m.status === 'ACTIVE').map((m) => ({ id: m.id, name: m.meterNumber }));
    }
    if (!this.registered.error() || !this.readings.hasValue()) return [];
    return [...new Set(this.readings.value().content.map((r) => r.meterId))].map((id) => ({ id, name: `no. ${id}` }));
  });
  protected readonly loading = computed(() => this.registered.isLoading() || this.readings.isLoading());

  protected readonly meterId = linkedSignal<number | undefined>(() => this.meters()[0]?.id);
  protected readonly value = signal<number | null>(null);
  protected readonly date = signal(this.today);
  protected readonly source = signal<ReadingSource>('MANUAL');

  protected readonly history = computed(() =>
    this.readings.hasValue() ? this.readings.value().content.filter((r) => r.meterId === this.meterId()) : []);
  /** The reading just before the chosen date: the new value cannot be lower. */
  protected readonly previous = computed(() => this.history().find((r) => r.readingDate < this.date()));
  protected readonly used = computed(() => {
    const value = this.value();
    const previous = this.previous();
    return value === null || !previous ? null : value - previous.readingValueKWh;
  });

  protected readonly saving = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');

  protected save() {
    this.saving.set(true);
    this.message.set('');
    this.error.set('');
    this.api.recordReading({
      meterId: this.meterId()!,
      readingValueKWh: this.value()!,
      readingDate: this.date(),
      source: this.source(),
    }).subscribe({
      next: ({ updatedConsumption }) => {
        this.saving.set(false);
        this.message.set(updatedConsumption.length
          ? 'Reading saved and consumption updated.'
          : 'Reading saved. Consumption is calculated from the second reading.');
        this.value.set(null);
        this.readings.reload();
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(errorMessage(e));
      },
    });
  }
}
