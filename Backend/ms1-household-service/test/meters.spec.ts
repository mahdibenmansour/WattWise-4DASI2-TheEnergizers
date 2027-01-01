import { INestApplication } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import { Client } from 'pg';
import request from 'supertest';
import { DataSource } from 'typeorm';
import { AppModule } from '../src/app.module';
import { setupApp } from '../src/app.setup';
import { OutboxEvent } from '../src/events/outbox-event.entity';
import { EventPublisher } from '../src/events/event-publisher';
import { Household } from '../src/households/household.entity';

/** The meter API, from HTTP to PostgreSQL. Uses its own "ms1_test" schema, never the real tables. */
describe('Meters API', () => {
  let app: INestApplication;
  let db: DataSource;
  let home: number;
  let otherHome: number;

  beforeAll(async () => {
    process.env.DB_URL ??= 'postgres://wattwise:wattwise@localhost:5432/household_db';
    Object.assign(process.env, { DB_SCHEMA: 'ms1_test', EUREKA_ENABLED: 'false', MESSAGING_ENABLED: 'false' });
    const client = new Client(process.env.DB_URL);
    await client.connect();
    await client.query('DROP SCHEMA IF EXISTS ms1_test CASCADE; CREATE SCHEMA ms1_test');
    await client.end();

    const module = await Test.createTestingModule({ imports: [AppModule] }).compile();
    app = await setupApp(module.createNestApplication()).init();
    db = app.get(DataSource);
  });

  afterAll(() => app?.close());

  beforeEach(async () => {
    await db.query('TRUNCATE ms1_test.households, ms1_test.outbox_events CASCADE');
    home = (await db.manager.save(Household, { name: 'A' })).id;
    otherHome = (await db.manager.save(Household, { name: 'B' })).id;
  });

  const http = () => request(app.getHttpServer());
  const url = (household: number | string, meter?: number) =>
    `/api/v1/households/${household}/meters${meter === undefined ? '' : `/${meter}`}`;
  const meter = (meterNumber: string) => ({ meterNumber, meterType: 'SINGLE_PHASE', subscribedPower: 6.5 });
  const register = async (household: number, number: string): Promise<number> =>
    (await http().post(url(household)).send(meter(number)).expect(201)).body.id;
  const events = () => db.manager.find(OutboxEvent);

  it('registers a meter and queues the event for MS2', async () => {
    const id = await register(home, '0123456');
    const { body } = await http().get(url(home, id)).expect(200);
    expect(body).toEqual({
      id, householdId: home, meterNumber: '0123456', meterType: 'SINGLE_PHASE',
      subscribedPower: 6.5, status: 'ACTIVE', installedAt: null,
    });

    const waiting = await events();
    expect(waiting).toHaveLength(1);
    expect(waiting[0]).toMatchObject({ routingKey: 'meter.registered', publishedAt: null });
    expect(JSON.parse(waiting[0].body)).toEqual({
      eventId: waiting[0].eventId, eventType: 'MeterRegistered', version: 1,
      occurredAt: expect.any(String), source: 'ms1-household-service', payload: { householdId: home, meterId: id },
    });
  });

  it('keeps meter numbers unique, even for simultaneous requests', async () => {
    const answers = await Promise.all(
      [home, otherHome, home, otherHome].map((h) => http().post(url(h)).send(meter('0123456'))),
    );
    expect(answers.map((a) => a.status).sort()).toEqual([201, 409, 409, 409]);
    const refused = answers.find((a) => a.status === 409)!;
    expect(refused.type).toBe('application/problem+json');
    expect(refused.body).toMatchObject({ status: 409, error: 'METER_ALREADY_EXISTS' });
    expect(await events()).toHaveLength(1);
  });

  it('saves no meter when its event cannot be saved', async () => {
    const spy = jest.spyOn(app.get(EventPublisher), 'publish').mockRejectedValueOnce(new Error('test failure'));
    await http().post(url(home)).send(meter('0123456')).expect(500);
    spy.mockRestore();
    expect((await http().get(url(home))).body).toEqual([]);
  });

  it('refuses invalid requests', async () => {
    const { body } = await http().post(url(home)).send({ ...meter(''), subscribedPower: -1 }).expect(400);
    expect(body.error).toBe('VALIDATION_FAILED');
    expect(Object.keys(body.errors).sort()).toEqual(['meterNumber', 'subscribedPower']);
    await http().post(url(home)).expect(400);
    for (const wrong of [{ meterType: 'NUCLEAR' }, { installedAt: '2999-01-01' }, { installedAt: '2024-02-31' },
      { installedAt: '12/05/2024' }, { subscribedPower: '6' }, { subscribedPower: 6.123 }]) {
      await http().post(url(home)).send({ ...meter('1'), ...wrong }).expect(400);
    }
    const malformed = await http().post(url(home)).type('json').send('{oops').expect(400);
    expect(malformed.body.error).toBe('MALFORMED_REQUEST');
    await http().get(url('abc')).expect(400);
    await http().get(url('99999999999')).expect(400);
    await http().post(url(999999)).send(meter('1')).expect(404);
    await http().get(url(999999)).expect(404);
  });

  it('only shows a household its own meters', async () => {
    const id = await register(home, '0123456');
    expect((await http().get(url(home))).body).toHaveLength(1);
    expect((await http().get(url(otherHome))).body).toEqual([]);
    await http().get(url(otherHome, id)).expect(404);
    await http().patch(`${url(otherHome, id)}/deactivate`).expect(404);
  });

  it('updates then deactivates a meter', async () => {
    const id = await register(home, '0123456');
    const change = { meterType: 'THREE_PHASE', subscribedPower: 9, installedAt: '2024-05-12' };
    const { body } = await http().put(url(home, id)).send({ ...change, meterNumber: 'OTHER' }).expect(200);
    expect(body).toMatchObject({ ...change, meterNumber: '0123456' });
    await http().patch(`${url(home, id)}/deactivate`).expect(204);
    await http().patch(`${url(home, id)}/deactivate`).expect(204);
    expect((await http().get(url(home, id))).body.status).toBe('INACTIVE');
    await http().put(url(home, id)).send(change).expect(409);
  });

  it('deletes the meters with their household', async () => {
    await register(home, '0123456');
    await db.manager.delete(Household, home);
    await register(otherHome, '0123456');
  });

  it('answers the hello and health checks', async () => {
    await http().get('/api/v1/hello').expect(200);
    expect((await http().get('/actuator/health').expect(200)).body).toEqual({ status: 'UP' });
  });
});
