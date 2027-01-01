import { Logger } from '@nestjs/common';
import { existsSync } from 'node:fs';

interface ConfigServerResponse {
  propertySources: { source: Record<string, unknown> }[];
}

/**
 * Settings are environment variables. In order of priority: the real environment, the .env file,
 * then config-repo/ms1-household-service.yml on the Config Server. MS1 still starts without that server.
 */
export async function loadSettings(): Promise<void> {
  if (existsSync('.env')) process.loadEnvFile('.env');
  const url = process.env.CONFIG_SERVER_URL ?? 'http://localhost:8888';
  try {
    const response = await fetch(`${url}/ms1-household-service/default`, { signal: AbortSignal.timeout(5000) });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const { propertySources } = (await response.json()) as ConfigServerResponse;
    for (const { source } of propertySources) { // most specific file first
      for (const [name, value] of Object.entries(source)) {
        if (/^[A-Z_]+$/.test(name)) process.env[name] ??= String(value);
      }
    }
    Logger.log(`Settings read from ${url}`, 'ConfigServer');
  } catch (e) {
    Logger.warn(`Config Server not used (${url}): ${(e as Error).message}`, 'ConfigServer');
  }
}
