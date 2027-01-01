import { HttpException, HttpStatus, ValidationError } from '@nestjs/common';

/** A refused request: HTTP status + stable error code (for the frontend) + readable message. */
export class BusinessException extends HttpException {
  constructor(
    status: HttpStatus,
    readonly code: string,
    message: string,
    readonly errors?: Record<string, string>,
  ) {
    super(message, status);
  }

  static badRequest(code: string, message: string) {
    return new BusinessException(HttpStatus.BAD_REQUEST, code, message);
  }

  static notFound(code: string, message: string) {
    return new BusinessException(HttpStatus.NOT_FOUND, code, message);
  }

  static conflict(code: string, message: string) {
    return new BusinessException(HttpStatus.CONFLICT, code, message);
  }
}

/** Lists each wrong field of the JSON body. */
export function validationFailed(fields: ValidationError[]): BusinessException {
  const errors = Object.fromEntries(
    fields.map((f) => [f.property, Object.values(f.constraints ?? {})[0] ?? 'invalid value']),
  );
  return new BusinessException(HttpStatus.BAD_REQUEST, 'VALIDATION_FAILED', 'Some fields are invalid', errors);
}
