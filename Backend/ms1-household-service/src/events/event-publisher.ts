import { Injectable } from '@nestjs/common';
import { randomUUID } from 'node:crypto';
import { EntityManager } from 'typeorm';
import { OutboxEvent } from './outbox-event.entity';

/**
 * For every MS1 event (HouseholdCreated, MeterRegistered, ApplianceAdded, HouseholdDeleted).
 * Saves the event in the outbox table, in the caller's transaction; OutboxRelay sends it to RabbitMQ.
 */
@Injectable()
export class EventPublisher {
  async publish(tx: EntityManager, eventType: string, routingKey: string, payload: object): Promise<void> {
    const eventId = randomUUID();
    const createdAt = new Date();
    const envelope = {
      eventId,
      eventType,
      version: 1,
      occurredAt: createdAt.toISOString(),
      source: 'ms1-household-service',
      payload,
    };
    await tx.insert(OutboxEvent, { eventId, eventType, routingKey, createdAt, body: JSON.stringify(envelope) });
  }
}
