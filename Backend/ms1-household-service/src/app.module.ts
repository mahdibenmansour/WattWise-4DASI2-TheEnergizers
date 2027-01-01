import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { EurekaService } from './discovery/eureka.service';
import { HealthController } from './health/health.controller';
import { HouseholdsModule } from './households/households.module';
import { MetersModule } from './meters/meters.module';

/** One module per part of MS1: add yours to the imports. */
@Module({
  imports: [
    TypeOrmModule.forRootAsync({
      useFactory: () => ({
        type: 'postgres' as const,
        url: process.env.DB_URL ?? 'postgres://wattwise:wattwise@localhost:5432/household_db',
        schema: process.env.DB_SCHEMA,
        autoLoadEntities: true,
        synchronize: true, // creates and updates the tables from the entities (development only)
      }),
    }),
    HouseholdsModule,
    MetersModule,
  ],
  controllers: [HealthController],
  providers: [EurekaService],
})
export class AppModule {}
