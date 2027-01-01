import { DatePipe } from '@angular/common';
import { Component, inject, linkedSignal, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Observable } from 'rxjs';
import { errorMessage } from '../../core/error-message';
import { HouseholdContext } from '../../core/household-context';
import { Meter, MetersApi, MeterType } from './meters.api';

@Component({
  selector: 'app-meters-page',
  imports: [FormsModule, DatePipe],
  templateUrl: './meters-page.html',
})
export class MetersPage {
  private readonly api = inject(MetersApi);
  protected readonly household = inject(HouseholdContext);
  protected readonly errorMessage = errorMessage;
  protected readonly today = new Date().toLocaleDateString('en-CA');

  protected readonly meters = this.api.list();
  /** The form edits this meter, or registers a new one when null. */
  protected readonly editing = linkedSignal<number, Meter | null>({ source: this.household.id, computation: () => null });
  protected readonly saving = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');

  protected meterNumber = '';
  protected meterType: MeterType = 'SINGLE_PHASE';
  protected subscribedPower: number | null = null;
  protected installedAt = '';

  protected edit(meter: Meter) {
    this.editing.set(meter);
    this.meterNumber = meter.meterNumber;
    this.meterType = meter.meterType;
    this.subscribedPower = meter.subscribedPower;
    this.installedAt = meter.installedAt ?? '';
    this.message.set('');
    this.error.set('');
  }

  protected reset(form: NgForm) {
    this.editing.set(null);
    form.resetForm({ meterNumber: '', meterType: 'SINGLE_PHASE', subscribedPower: null, installedAt: '' });
  }

  protected save(form: NgForm) {
    const change = {
      meterType: this.meterType,
      subscribedPower: this.subscribedPower!,
      installedAt: this.installedAt || null,
    };
    const meter = this.editing();
    if (meter) {
      this.send(this.api.update(meter.id, change), 'Meter updated.', form);
    } else {
      const meterNumber = this.meterNumber.trim();
      this.send(this.api.register({ ...change, meterNumber }),
        'Meter registered. You can record its readings in a few seconds.', form);
    }
  }

  protected deactivate(meter: Meter, form: NgForm) {
    if (confirm(`Deactivate meter ${meter.meterNumber}? It cannot be activated again.`)) {
      this.send(this.api.deactivate(meter.id), 'Meter deactivated.', form);
    }
  }

  private send(request: Observable<unknown>, success: string, form: NgForm) {
    this.saving.set(true);
    this.message.set('');
    this.error.set('');
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.message.set(success);
        this.reset(form);
        this.meters.reload();
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(errorMessage(e));
      },
    });
  }
}
