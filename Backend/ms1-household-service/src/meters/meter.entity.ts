import { Column, Entity, Index, JoinColumn, ManyToOne, PrimaryGeneratedColumn, Unique } from 'typeorm';
import { Household } from '../households/household.entity';

export enum MeterType {
  SINGLE_PHASE = 'SINGLE_PHASE',
  THREE_PHASE = 'THREE_PHASE',
}

export enum MeterStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
}

/** A STEG meter. It belongs to one household and is deleted with it. */
@Entity('electricity_meters')
@Unique('uk_meter_number', ['meterNumber'])
export class ElectricityMeter {
  @PrimaryGeneratedColumn()
  id: number;

  @Index('idx_meter_household')
  @Column()
  householdId: number;

  @ManyToOne(() => Household, { nullable: false, onDelete: 'CASCADE' })
  @JoinColumn({ name: 'householdId' })
  household?: Household;

  /** Number printed on the meter, unique on the whole platform. */
  @Column({ length: 30 })
  meterNumber: string;

  @Column({ type: 'varchar', length: 20 })
  meterType: MeterType;

  /** In kVA. PostgreSQL returns numeric values as text, so they are converted back to numbers. */
  @Column({ type: 'numeric', precision: 8, scale: 2, transformer: { to: (v) => v, from: Number } })
  subscribedPower: number;

  @Column({ type: 'varchar', length: 20, default: MeterStatus.ACTIVE })
  status: MeterStatus;

  @Column({ type: 'date', nullable: true })
  installedAt: string | null;
}
