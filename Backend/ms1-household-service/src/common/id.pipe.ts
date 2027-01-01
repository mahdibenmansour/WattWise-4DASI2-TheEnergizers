import { ArgumentMetadata, Injectable, PipeTransform } from '@nestjs/common';
import { BusinessException } from './business.exception';

const MAX_ID = 2_147_483_647; // PostgreSQL integer

/** Reads an id from the URL: @Param('householdId', IdPipe) householdId: number */
@Injectable()
export class IdPipe implements PipeTransform<string, number> {
  transform(value: string, { data }: ArgumentMetadata): number {
    const id = Number(value);
    if (!/^\d+$/.test(value) || id > MAX_ID) {
      throw BusinessException.badRequest('INVALID_PARAMETER', `Parameter '${data}' has an invalid value: ${value}`);
    }
    return id;
  }
}
