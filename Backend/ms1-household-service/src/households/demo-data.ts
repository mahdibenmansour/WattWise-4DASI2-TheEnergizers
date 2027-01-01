import { Injectable, OnApplicationBootstrap } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { Household } from './household.entity';

/** Only with DEMO_DATA=true: one household (id 1), to try the meters before the household API exists. */
@Injectable()
export class DemoData implements OnApplicationBootstrap {
  constructor(@InjectRepository(Household) private readonly households: Repository<Household>) {}

  async onApplicationBootstrap() {
    if (process.env.DEMO_DATA !== 'true' || (await this.households.count()) > 0) return;
    await this.households.save({ name: 'Demo household', city: 'Tunis', numberOfOccupants: 4 });
  }
}
