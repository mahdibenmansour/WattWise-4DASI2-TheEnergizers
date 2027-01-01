import { INestApplication, ValidationPipe } from '@nestjs/common';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import { validationFailed } from './common/business.exception';
import { ProblemFilter } from './common/problem.filter';

/** Everything the HTTP side needs. Also used by the tests, so they check the real behaviour. */
export function setupApp(app: INestApplication): INestApplication {
  app.setGlobalPrefix('api/v1', { exclude: ['actuator/health'] });
  app.useGlobalPipes(new ValidationPipe({ transform: true, whitelist: true, exceptionFactory: validationFailed }));
  app.useGlobalFilters(new ProblemFilter());

  const document = new DocumentBuilder().setTitle('MS1 Household Service').setVersion('v1').build();
  SwaggerModule.setup('swagger-ui.html', app, () => SwaggerModule.createDocument(app, document), {
    jsonDocumentUrl: 'api-docs',
  });
  return app;
}
