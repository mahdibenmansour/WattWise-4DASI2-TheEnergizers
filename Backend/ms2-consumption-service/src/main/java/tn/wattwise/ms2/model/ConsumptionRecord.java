package tn.wattwise.ms2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/** Measured consumption of one meter over a day or a calendar month (both dates included). */
@Entity
@Table(name = "consumption_records", indexes = {
        @Index(name = "idx_record_household", columnList = "householdId, periodType, periodEnd"),
        @Index(name = "idx_record_meter", columnList = "meterId, periodType, periodEnd")})
@Getter @Setter @NoArgsConstructor
public class ConsumptionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long meterId;

    @Column(nullable = false)
    private Long householdId;

    @Column(nullable = false)
    private LocalDate periodStart;

    @Column(nullable = false)
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PeriodType periodType;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal consumedKWh;

    /** False while a month is only partly covered by readings (first month, or month in progress). */
    @Column(nullable = false)
    private boolean complete;

    public YearMonth month() {
        return YearMonth.from(periodEnd);
    }
}
