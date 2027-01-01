import { Body, Controller, Get, HttpCode, Param, Patch, Post, Put } from '@nestjs/common';
import { ApiOperation, ApiTags } from '@nestjs/swagger';
import { IdPipe } from '../common/id.pipe';
import { MeterRequest, MeterResponse, MeterUpdateRequest } from './meter.dto';
import { MetersService } from './meters.service';

/** Everything is under /households, the only MS1 path routed by the gateway. */
@ApiTags('Electricity meters')
@Controller('households/:householdId/meters')
export class MetersController {
  constructor(private readonly meters: MetersService) {}

  @ApiOperation({
    summary: 'Register a meter',
    description: 'Publishes MeterRegistered. 404 unknown household, 409 meter number already registered',
  })
  @Post()
  register(@Param('householdId', IdPipe) householdId: number, @Body() request: MeterRequest): Promise<MeterResponse> {
    return this.meters.register(householdId, request);
  }

  @ApiOperation({ summary: 'Meters of a household' })
  @Get()
  list(@Param('householdId', IdPipe) householdId: number): Promise<MeterResponse[]> {
    return this.meters.list(householdId);
  }

  @ApiOperation({ summary: 'One meter' })
  @Get(':meterId')
  get(
    @Param('householdId', IdPipe) householdId: number,
    @Param('meterId', IdPipe) meterId: number,
  ): Promise<MeterResponse> {
    return this.meters.get(householdId, meterId);
  }

  @ApiOperation({ summary: 'Update a meter', description: 'The meter number cannot change. 409 when deactivated' })
  @Put(':meterId')
  update(
    @Param('householdId', IdPipe) householdId: number,
    @Param('meterId', IdPipe) meterId: number,
    @Body() request: MeterUpdateRequest,
  ): Promise<MeterResponse> {
    return this.meters.update(householdId, meterId, request);
  }

  @ApiOperation({ summary: 'Deactivate a meter' })
  @Patch(':meterId/deactivate')
  @HttpCode(204)
  deactivate(
    @Param('householdId', IdPipe) householdId: number,
    @Param('meterId', IdPipe) meterId: number,
  ): Promise<void> {
    return this.meters.deactivate(householdId, meterId);
  }
}
