import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { EventPublisher } from './event-publisher';
import { OutboxEvent } from './outbox-event.entity';
import { OutboxRelay } from './outbox-relay';

@Module({
  imports: [TypeOrmModule.forFeature([OutboxEvent])],
  providers: [EventPublisher, OutboxRelay],
  exports: [EventPublisher],
})
export class EventsModule {}
