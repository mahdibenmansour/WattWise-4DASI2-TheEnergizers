import { Controller, Get, Res } from '@nestjs/common';
import { ApiOperation, ApiTags } from '@nestjs/swagger';
import type { Response } from 'express';
import { DataSource } from 'typeorm';

@ApiTags('MS1 Household Service')
@Controller()
export class HealthController {
  constructor(private readonly dataSource: DataSource) {}

  @ApiOperation({ summary: 'Check that MS1 is running' })
  @Get('hello')
  hello() {
    return { service: 'ms1-household-service', message: 'Hello from MS1 - User, Household & Meter Management!' };
  }

  /** Same address as in the Spring Boot services. DOWN (503) when the database does not answer. */
  @Get('actuator/health')
  async health(@Res({ passthrough: true }) response: Response) {
    try {
      await this.dataSource.query('SELECT 1');
      return { status: 'UP' };
    } catch {
      response.status(503);
      return { status: 'DOWN' };
    }
  }
}
