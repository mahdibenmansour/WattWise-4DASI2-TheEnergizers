import { Logger } from '@nestjs/common';
import { NestFactory } from '@nestjs/core';
import { AppModule } from './app.module';
import { setupApp } from './app.setup';
import { loadSettings } from './common/settings';

async function bootstrap() {
  await loadSettings();
  const app = setupApp(await NestFactory.create(AppModule));
  app.enableShutdownHooks();
  const port = process.env.PORT ?? 8081;
  await app.listen(port);
  Logger.log(`Swagger: http://localhost:${port}/swagger-ui.html`, 'MS1');
}

void bootstrap();
