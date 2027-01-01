import { Injectable, Logger, OnApplicationBootstrap, OnApplicationShutdown } from '@nestjs/common';
import { networkInterfaces } from 'node:os';

const APP = 'ms1-household-service';
const HEARTBEAT_MS = 30_000;
const RETRY_MS = 5_000;

/**
 * Registers MS1 in Eureka, so the gateway finds it by name (lb://ms1-household-service).
 * Uses Eureka's REST API directly: register (POST), heartbeat (PUT), leave (DELETE).
 */
@Injectable()
export class EurekaService implements OnApplicationBootstrap, OnApplicationShutdown {
  private readonly logger = new Logger(EurekaService.name);
  private readonly port = Number(process.env.PORT ?? 8081);
  private readonly ip = process.env.HOST_IP ?? localIp();
  private readonly instanceId = `${this.ip}:${APP}:${this.port}`;
  private registered = false;
  private stopped = false;
  private timer?: NodeJS.Timeout;

  onApplicationBootstrap() {
    if (process.env.EUREKA_ENABLED !== 'false') void this.beat();
  }

  async onApplicationShutdown() {
    this.stopped = true;
    clearTimeout(this.timer);
    if (this.registered) await this.call('DELETE', `/${this.instanceId}`).catch(() => undefined);
  }

  private async beat(): Promise<void> {
    try {
      if (this.registered) {
        await this.call('PUT', `/${this.instanceId}`); // 404 if Eureka restarted and forgot us
      } else {
        await this.call('POST', '', { instance: this.instance() });
        this.registered = true;
        this.logger.log(`Registered in Eureka as ${this.instanceId}`);
      }
    } catch (e) {
      this.registered = false;
      this.logger.warn(`Eureka unavailable, trying again: ${(e as Error).message}`);
    }
    if (!this.stopped) this.timer = setTimeout(() => void this.beat(), this.registered ? HEARTBEAT_MS : RETRY_MS);
  }

  private async call(method: string, path: string, body?: object): Promise<void> {
    const url = process.env.EUREKA_URL ?? 'http://localhost:8761/eureka';
    const response = await fetch(`${url.replace(/\/$/, '')}/apps/${APP.toUpperCase()}${path}`, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: body && JSON.stringify(body),
      signal: AbortSignal.timeout(5000),
    });
    if (!response.ok) throw new Error(`${method} returned HTTP ${response.status}`);
  }

  private instance() {
    const home = `http://${this.ip}:${this.port}`;
    return {
      instanceId: this.instanceId,
      app: APP.toUpperCase(),
      hostName: this.ip,
      ipAddr: this.ip,
      vipAddress: APP,
      secureVipAddress: APP,
      status: 'UP',
      port: { $: this.port, '@enabled': 'true' },
      securePort: { $: 443, '@enabled': 'false' },
      homePageUrl: `${home}/`,
      statusPageUrl: `${home}/swagger-ui.html`, // the link on the Eureka dashboard opens Swagger
      healthCheckUrl: `${home}/actuator/health`,
      leaseInfo: { renewalIntervalInSecs: 30, durationInSecs: 90 },
      dataCenterInfo: { '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo', name: 'MyOwn' },
    };
  }
}

/** First network address of this PC. Set HOST_IP when it is not the right one (VPN, virtual network card). */
function localIp(): string {
  const addresses = Object.values(networkInterfaces()).flatMap((list) => list ?? []);
  return addresses.find((a) => a.family === 'IPv4' && !a.internal)?.address ?? '127.0.0.1';
}
