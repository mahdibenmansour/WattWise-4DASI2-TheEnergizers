import { Injectable, Logger, OnApplicationBootstrap, OnApplicationShutdown } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { ChannelModel, ConfirmChannel, connect } from 'amqplib';
import { IsNull, Repository } from 'typeorm';
import { OutboxEvent } from './outbox-event.entity';

const EXCHANGE = 'wattwise.events';

/** Regularly sends the waiting events in order. If RabbitMQ is down they stay in the outbox. */
@Injectable()
export class OutboxRelay implements OnApplicationBootstrap, OnApplicationShutdown {
  private readonly logger = new Logger(OutboxRelay.name);
  private connection?: ChannelModel;
  private channel?: ConfirmChannel;
  private timer?: NodeJS.Timeout;
  private running?: Promise<void>;
  private stopped = false;

  constructor(@InjectRepository(OutboxEvent) private readonly outbox: Repository<OutboxEvent>) {}

  onApplicationBootstrap() {
    if (process.env.MESSAGING_ENABLED !== 'false') this.scheduleNext();
  }

  async onApplicationShutdown() {
    this.stopped = true;
    clearTimeout(this.timer);
    await this.running;
    await this.connection?.close().catch(() => undefined);
  }

  /** The next round starts only after the previous one, so an event is never sent by two rounds. */
  private scheduleNext() {
    if (this.stopped) return;
    this.timer = setTimeout(() => {
      this.running = this.publishPendingEvents().finally(() => this.scheduleNext());
    }, Number(process.env.OUTBOX_INTERVAL_MS ?? 2000));
  }

  private async publishPendingEvents(): Promise<void> {
    try {
      const waiting = await this.outbox.find({ where: { publishedAt: IsNull() }, order: { id: 'ASC' }, take: 100 });
      for (const event of waiting) {
        const channel = await this.openChannel();
        channel.publish(EXCHANGE, event.routingKey, Buffer.from(event.body), {
          contentType: 'application/json',
          contentEncoding: 'UTF-8',
          persistent: true,
          messageId: event.eventId,
          type: event.eventType,
        });
        await channel.waitForConfirms(); // RabbitMQ says it has stored the message
        await this.outbox.update(event.id, { publishedAt: new Date() });
        this.logger.log(`Published ${event.eventType} ${event.eventId}`);
      }
    } catch (e) { // keep the order: start again from this event next time
      this.logger.warn(`Events will be sent later: ${(e as Error).message || (e as { code?: string }).code}`);
      const broken = this.connection;
      this.forgetConnection();
      await broken?.close().catch(() => undefined);
    }
  }

  private async openChannel(): Promise<ConfirmChannel> {
    if (this.channel) return this.channel;
    this.connection = await connect({
      hostname: process.env.RABBITMQ_HOST ?? 'localhost',
      username: process.env.RABBITMQ_USER ?? 'guest',
      password: process.env.RABBITMQ_PASSWORD ?? 'guest',
    }, { timeout: 5000 });
    this.connection.on('error', () => undefined); // always followed by "close"
    this.connection.on('close', () => this.forgetConnection());
    const channel = await this.connection.createConfirmChannel();
    channel.on('error', (e: Error) => this.logger.warn(e.message));
    await channel.assertExchange(EXCHANGE, 'topic', { durable: true });
    this.channel = channel;
    return channel;
  }

  private forgetConnection() {
    this.connection = undefined;
    this.channel = undefined;
  }
}
