import { OmitType } from '@nestjs/swagger';
import { IsDateString, IsEnum, IsNumber, IsOptional, IsPositive, Matches, Max } from 'class-validator';
import { IsPastOrPresent } from '../common/past-or-present';
import { ElectricityMeter, MeterStatus, MeterType } from './meter.entity';

export class MeterRequest {
  /**
   * Number printed on the meter
   * @example "0123456"
   */
  @Matches(/^[0-9A-Za-z-]{1,30}$/, { message: 'must contain 1 to 30 letters, digits or dashes' })
  meterNumber: string;

  @IsEnum(MeterType)
  meterType: MeterType;

  /**
   * In kVA
   * @example 6
   */
  @IsPositive()
  @Max(999999.99)
  @IsNumber({ maxDecimalPlaces: 2 })
  subscribedPower: number;

  /** @example "2024-05-12" */
  @IsOptional()
  @IsPastOrPresent()
  @IsDateString({ strict: true })
  @Matches(/^\d{4}-\d{2}-\d{2}$/, { message: 'must be written YYYY-MM-DD' })
  installedAt?: string;
}

/** The meter number cannot change: a new number means a new meter. */
export class MeterUpdateRequest extends OmitType(MeterRequest, ['meterNumber']) {}

export class MeterResponse {
  id: number;
  householdId: number;
  meterNumber: string;
  meterType: MeterType;
  subscribedPower: number;
  status: MeterStatus;
  installedAt: string | null;

  static from(m: ElectricityMeter): MeterResponse {
    return {
      id: m.id,
      householdId: m.householdId,
      meterNumber: m.meterNumber,
      meterType: m.meterType,
      subscribedPower: m.subscribedPower,
      status: m.status,
      installedAt: m.installedAt,
    };
  }
}
