import { Injectable, signal } from '@angular/core';

const KEY = 'wattwise.household';

/** The household shown on every screen. Later it will come from the household_ids claim of the login token. */
@Injectable({ providedIn: 'root' })
export class HouseholdContext {
  private readonly current = signal(Number(localStorage.getItem(KEY)) || 1);
  readonly id = this.current.asReadonly();

  choose(id: number) {
    if (!Number.isInteger(id) || id < 1) return;
    localStorage.setItem(KEY, String(id));
    this.current.set(id);
  }
}
