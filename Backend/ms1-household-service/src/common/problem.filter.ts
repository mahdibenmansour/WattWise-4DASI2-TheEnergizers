import { ArgumentsHost, Catch, ExceptionFilter, HttpException, HttpStatus, Logger } from '@nestjs/common';
import type { Request, Response } from 'express';
import { STATUS_CODES } from 'node:http';
import { BusinessException } from './business.exception';

/** Same error format as the Spring Boot services (ProblemDetail), plus our "error" code. */
@Catch()
export class ProblemFilter implements ExceptionFilter {
  private readonly logger = new Logger(ProblemFilter.name);

  catch(exception: unknown, host: ArgumentsHost) {
    const http = host.switchToHttp();
    let status: number = HttpStatus.INTERNAL_SERVER_ERROR;
    let error = 'INTERNAL_ERROR';
    let detail = 'Unexpected error';
    let errors: Record<string, string> | undefined;

    if (exception instanceof BusinessException) {
      status = exception.getStatus();
      error = exception.code;
      detail = exception.message;
      errors = exception.errors;
    } else if (exception instanceof HttpException) { // raised by NestJS: unknown URL, invalid JSON...
      status = exception.getStatus();
      error = status === 400 ? 'MALFORMED_REQUEST' : (HttpStatus[status] ?? 'HTTP_ERROR');
      detail = exception.message;
    } else {
      this.logger.error(exception instanceof Error ? exception.stack : exception);
    }

    http.getResponse<Response>().status(status).type('application/problem+json').send(JSON.stringify({
      type: 'about:blank',
      title: STATUS_CODES[status],
      status,
      detail,
      instance: http.getRequest<Request>().path,
      error,
      errors,
    }));
  }
}
