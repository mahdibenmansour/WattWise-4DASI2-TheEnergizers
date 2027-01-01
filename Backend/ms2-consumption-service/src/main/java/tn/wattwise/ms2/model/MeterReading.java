package tn.wattwise.ms2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Value shown by the meter (cumulative index) at the end of a day. */
@Entity
@Table(name = "meter_readings",
        uniqueConstraints = @UniqueConstraint(name = "uk_reading_meter_date", columnNames = {"meterId", "readingDate"}),
        indexes = @Index(name = "idx_reading_household", columnList = "householdId"))
@Getter @Setter @NoArgsConstructor
public class MeterReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long meterId;

    @Column(nullable = false)
    private Long householdId;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal readingValueKWh;

    @Column(nullable = false)
    private LocalDate readingDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReadingSource source;
}
