import { Column, CreateDateColumn, Entity, PrimaryGeneratedColumn } from 'typeorm';

/** Table only, as in the class diagram: meters need it. The household API is a separate part of MS1. */
@Entity('households')
export class Household {
  @PrimaryGeneratedColumn()
  id: number;

  @Column()
  name: string;

  @Column({ type: 'varchar', nullable: true })
  address: string | null;

  @Column({ type: 'varchar', nullable: true })
  city: string | null;

  @Column({ type: 'double precision', nullable: true })
  latitude: number | null;

  @Column({ type: 'double precision', nullable: true })
  longitude: number | null;

  @Column({ type: 'double precision', nullable: true })
  surfaceArea: number | null;

  @Column({ type: 'integer', nullable: true })
  numberOfOccupants: number | null;

  @Column({ type: 'varchar', nullable: true })
  ownerKeycloakId: string | null;

  @CreateDateColumn({ type: 'timestamptz' })
  createdAt: Date;
}
