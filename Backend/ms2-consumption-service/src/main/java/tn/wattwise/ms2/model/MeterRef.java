package tn.wattwise.ms2.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Local copy of "which meter belongs to which household", filled from MS1's MeterRegistered event.
 * Thanks to it, MS2 never has to call MS1 when a reading is saved.
 */
@Entity
@Table(name = "meter_refs", indexes = @Index(name = "idx_meter_ref_household", columnList = "householdId"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class MeterRef {

    /** Id given by MS1, not generated here. */
    @Id
    private Long meterId;

    @Column(nullable = false)
    private Long householdId;
}
