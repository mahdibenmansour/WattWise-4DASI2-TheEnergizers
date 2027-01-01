import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { DataSource, QueryFailedError, Repository } from 'typeorm';
import { BusinessException } from '../common/business.exception';
import { EventPublisher } from '../events/event-publisher';
import { Household } from '../households/household.entity';
import { MeterRequest, MeterResponse, MeterUpdateRequest } from './meter.dto';
import { ElectricityMeter, MeterStatus } from './meter.entity';

const UNIQUE_VIOLATION = '23505'; // PostgreSQL error code

/** Registration and life of the STEG meters of a household. */
@Injectable()
export class MetersService {
  constructor(
    @InjectRepository(ElectricityMeter) private readonly meters: Repository<ElectricityMeter>,
    @InjectRepository(Household) private readonly households: Repository<Household>,
    private readonly dataSource: DataSource,
    private readonly events: EventPublisher,
  ) {}

  /** Saves the meter and its MeterRegistered event in one transaction. MS2 then accepts its readings. */
  async register(householdId: number, request: MeterRequest): Promise<MeterResponse> {
    await this.requireHousehold(householdId);
    try {
      return await this.dataSource.transaction(async (tx) => {
        const meter = await tx.save(ElectricityMeter, {
          ...request,
          householdId,
          installedAt: request.installedAt ?? null,
          status: MeterStatus.ACTIVE,
        });
        // Contract: contracts/events/meter-registered.v1.json
        await this.events.publish(tx, 'MeterRegistered', 'meter.registered', { householdId, meterId: meter.id });
        return MeterResponse.from(meter);
      });
    } catch (e) {
      // The database decides, so two requests at the same moment cannot both succeed
      if (e instanceof QueryFailedError && e.driverError.code === UNIQUE_VIOLATION) {
        throw BusinessException.conflict('METER_ALREADY_EXISTS', `Meter ${request.meterNumber} is already registered`);
      }
      throw e;
    }
  }

  async list(householdId: number): Promise<MeterResponse[]> {
    await this.requireHousehold(householdId);
    const meters = await this.meters.find({ where: { householdId }, order: { id: 'ASC' } });
    return meters.map(MeterResponse.from);
  }

  async get(householdId: number, meterId: number): Promise<MeterResponse> {
    return MeterResponse.from(await this.requireMeter(householdId, meterId));
  }

  async update(householdId: number, meterId: number, request: MeterUpdateRequest): Promise<MeterResponse> {
    const meter = await this.requireMeter(householdId, meterId);
    if (meter.status === MeterStatus.INACTIVE) {
      throw BusinessException.conflict('METER_INACTIVE', `Meter ${meterId} is deactivated`);
    }
    meter.meterType = request.meterType;
    meter.subscribedPower = request.subscribedPower;
    meter.installedAt = request.installedAt ?? null;
    return MeterResponse.from(await this.meters.save(meter));
  }

  /** The meter is kept, because past consumption refers to it. Calling it twice changes nothing. */
  async deactivate(householdId: number, meterId: number): Promise<void> {
    await this.requireMeter(householdId, meterId);
    await this.meters.update(meterId, { status: MeterStatus.INACTIVE });
  }

  private async requireHousehold(id: number): Promise<void> {
    if (!(await this.households.existsBy({ id }))) {
      throw BusinessException.notFound('HOUSEHOLD_NOT_FOUND', `Household ${id} does not exist`);
    }
  }

  private async requireMeter(householdId: number, id: number): Promise<ElectricityMeter> {
    const meter = await this.meters.findOneBy({ id, householdId });
    if (!meter) throw BusinessException.notFound('METER_NOT_FOUND', `Household ${householdId} has no meter ${id}`);
    return meter;
  }
}
