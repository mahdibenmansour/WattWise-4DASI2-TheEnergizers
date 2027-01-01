import { Column, Entity, Index, PrimaryGeneratedColumn } from 'typeorm';

/** An event waiting to be sent to RabbitMQ. The numeric id keeps the order in which events happened. */
@Entity('outbox_events')
export class OutboxEvent {
  @PrimaryGeneratedColumn()
  id: number;

  @Column({ type: 'uuid', unique: true })
  eventId: string;

  @Column()
  eventType: string;

  @Column()
  routingKey: string;

  /** The whole envelope as JSON. */
  @Column({ type: 'text' })
  body: string;

  @Column({ type: 'timestamptz' })
  createdAt: Date;

  /** Null until RabbitMQ confirmed it. */
  @Index('idx_outbox_published')
  @Column({ type: 'timestamptz', nullable: true })
  publishedAt: Date | null;
}
