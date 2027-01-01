import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { EventsModule } from '../events/events.module';
import { HouseholdsModule } from '../households/households.module';
import { ElectricityMeter } from './meter.entity';
import { MetersController } from './meters.controller';
import { MetersService } from './meters.service';

@Module({
  imports: [TypeOrmModule.forFeature([ElectricityMeter]), HouseholdsModule, EventsModule],
  controllers: [MetersController],
  providers: [MetersService],
})
export class MetersModule {}
