import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { DemoData } from './demo-data';
import { Household } from './household.entity';

@Module({
  imports: [TypeOrmModule.forFeature([Household])],
  providers: [DemoData],
  exports: [TypeOrmModule],
})
export class HouseholdsModule {}
