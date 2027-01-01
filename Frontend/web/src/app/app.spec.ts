import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { HouseholdContext } from './core/household-context';
import { ConsumptionPage } from './features/consumption/consumption-page';
import { ReadingPage } from './features/consumption/reading-page';
import { MetersPage } from './features/household/meters-page';

const page = (content: object[]) => ({ content, page: 0, size: 100, totalElements: content.length });
const meter = (id: number, status = 'ACTIVE') =>
  ({ id, householdId: 1, meterNumber: `TN-${id}`, meterType: 'SINGLE_PHASE', subscribedPower: 6, status, installedAt: null });
const reading = (id: number, readingDate: string, readingValueKWh: number) =>
  ({ id, meterId: 1, readingValueKWh, readingDate, source: 'MANUAL' });
const METERS = '/api/v1/households/1/meters';
const READINGS = '/api/v1/consumption/readings/1?size=100';
const BILLS = '/api/v1/bills/1?size=100';

describe('WattWise web', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  const text = (f: ComponentFixture<unknown>) => (f.nativeElement as HTMLElement).textContent!.replace(/\s+/g, ' ');
  const button = (f: ComponentFixture<unknown>, label: string) =>
    [...(f.nativeElement as HTMLElement).querySelectorAll('button')].find((b) => b.textContent!.includes(label))!;
  const fill = (f: ComponentFixture<unknown>, name: string, value: string) => {
    const input = (f.nativeElement as HTMLElement).querySelector<HTMLInputElement>(`[name=${name}]`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };

  it('shows one menu entry per service and keeps a valid household', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelectorAll('.menu a')).toHaveLength(8);
    const household = TestBed.inject(HouseholdContext);
    household.choose(12);
    household.choose(-3);
    expect(household.id()).toBe(12);
  });

  it('shows the month and replaces a bill made before a correction', async () => {
    const fixture = TestBed.createComponent(ConsumptionPage);
    fixture.detectChanges();
    http.expectOne('/api/v1/consumption/history/1?size=100').flush(page([
      { id: 8, meterId: 1, periodStart: '2026-11-01', periodEnd: '2026-11-30', consumedKWh: 300, complete: true },
      { id: 7, meterId: 1, periodStart: '2026-10-01', periodEnd: '2026-10-31', consumedKWh: 250, complete: true },
    ]));
    const bill = { id: 1, consumptionRecordId: 8, consumedKWh: 280, energyCost: 60, fixedFee: 2, taxes: 11.78,
      totalAmount: 73.78, tiers: [{ tierOrder: 1, kWh: 280, cost: 60 }], tariffPlan: 'Demo' };
    http.expectOne(BILLS).flush(page([bill]));
    http.expectOne(READINGS).flush(page([reading(2, '2026-11-30', 1300), reading(1, '2026-10-31', 1000)]));
    http.expectOne('/api/v1/consumption/forecast/1').flush({ detail: 'Not enough months' }, { status: 422, statusText: '' });
    http.expectOne(METERS).flush([meter(1)]);
    await Promise.resolve();
    fixture.detectChanges();
    http.expectOne('/api/v1/consumption/compare/1?period=2026-11').flush({ consumedKWh: 300, previousPeriod: '2026-10',
      previousKWh: 250, differenceKWh: 50, changePercent: 20, complete: true });
    await fixture.whenStable();
    expect(text(fixture)).toContain('300 kWh ▲ 20 % vs October (250 kWh)');
    expect(text(fixture)).toContain('10.0 kWh/day');
    expect(text(fixture)).toContain('Not enough months');
    expect(text(fixture)).toContain('TN-1');
    expect(text(fixture)).not.toContain('73.780');

    button(fixture, 'Estimate the bill').click();
    const request = http.expectOne('/api/v1/bills/estimates');
    expect(request.request.body).toEqual({ consumptionRecordId: 8 });
    request.flush({});
    fixture.detectChanges();
    http.expectOne(BILLS).flush(page([{ ...bill, id: 2, consumedKWh: 300, totalAmount: 80.5 }, bill]));
    await fixture.whenStable();
    expect(text(fixture)).toContain('80.500 TND');
  });

  it('records a reading and shows why one is refused', async () => {
    const fixture = TestBed.createComponent(ReadingPage);
    fixture.detectChanges();
    http.expectOne(METERS).flush([meter(1), meter(2, 'INACTIVE')]);
    http.expectOne(READINGS).flush(page([reading(1, '2026-10-31', 1000)]));
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelectorAll('option')).toHaveLength(1);

    fill(fixture, 'date', '2026-11-30');
    fill(fixture, 'value', '900');
    await fixture.whenStable();
    expect(text(fixture)).toContain('Lower than the reading of 31 Oct 2026');
    button(fixture, 'Save reading').click();
    http.expectOne('/api/v1/consumption/readings').flush({ detail: 'Too low' }, { status: 422, statusText: '' });
    await fixture.whenStable();
    expect(text(fixture)).toContain('Too low');

    fill(fixture, 'value', '1300');
    await fixture.whenStable();
    expect(text(fixture)).toContain('300 kWh since 31 Oct 2026');
    button(fixture, 'Save reading').click();
    const request = http.expectOne('/api/v1/consumption/readings');
    expect(request.request.body).toEqual(
      { householdId: 1, meterId: 1, readingValueKWh: 1300, readingDate: '2026-11-30', source: 'MANUAL' });
    request.flush({ updatedConsumption: [{}] });
    fixture.detectChanges();
    http.expectOne(READINGS).flush(page([]));
    await fixture.whenStable();
    expect(text(fixture)).toContain('consumption updated');
  });

  it('registers a meter', async () => {
    const fixture = TestBed.createComponent(MetersPage);
    fixture.detectChanges();
    http.expectOne(METERS).flush([]);
    await fixture.whenStable();
    expect(button(fixture, 'Register').disabled).toBe(true);
    fill(fixture, 'meterNumber', 'TN-9');
    fill(fixture, 'subscribedPower', '6');
    await fixture.whenStable();
    button(fixture, 'Register').click();
    const request = http.expectOne({ method: 'POST', url: METERS });
    expect(request.request.body).toEqual(
      { meterNumber: 'TN-9', meterType: 'SINGLE_PHASE', subscribedPower: 6, installedAt: null });
    request.flush(meter(9));
    fixture.detectChanges();
    http.expectOne({ method: 'GET', url: METERS }).flush([meter(9)]);
    await fixture.whenStable();
    expect(text(fixture)).toContain('Meter registered');
    expect(text(fixture)).toContain('TN-9');
  });
});
