package tn.wattwise.ms2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Latest prediction for one meter and one month. */
@Entity
@Table(name = "consumption_forecasts",
        uniqueConstraints = @UniqueConstraint(name = "uk_forecast_meter_period", columnNames = {"meterId", "forecastPeriod"}),
        indexes = @Index(name = "idx_forecast_household", columnList = "householdId"))
@Getter @Setter @NoArgsConstructor
public class ConsumptionForecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long householdId;

    @Column(nullable = false)
    private Long meterId;

    /** First day of the predicted month. */
    @Column(nullable = false)
    private LocalDate forecastPeriod;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal predictedKWh;

    /** Null when no tariff plan covers the predicted month. */
    @Column(precision = 14, scale = 3)
    private BigDecimal predictedBill;

    /** From 0 (very irregular history) to 1 (very regular history). */
    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal confidenceLevel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tariff_plan_id")
    private TariffPlan tariffPlan;
}
