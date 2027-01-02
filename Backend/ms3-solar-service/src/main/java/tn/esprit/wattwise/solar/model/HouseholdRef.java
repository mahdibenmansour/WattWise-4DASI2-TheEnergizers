package tn.esprit.wattwise.solar.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Local copy of "this household exists", filled by the events of MS1. MS3 keeps working when MS1 is down. */
@Entity
@Table(name = "household_refs")
@Getter @NoArgsConstructor @AllArgsConstructor
public class HouseholdRef {

    @Id
    private Long householdId;

    @Column(nullable = false)
    private Instant syncedAt;
}
