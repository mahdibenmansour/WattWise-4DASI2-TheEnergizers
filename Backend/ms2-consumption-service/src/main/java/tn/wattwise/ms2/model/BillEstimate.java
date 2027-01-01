package tn.wattwise.ms2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Estimated bill in TND. Amounts are copied here, so an old estimate never changes. */
@Entity
@Table(name = "bill_estimates", indexes = @Index(name = "idx_bill_household", columnList = "householdId"))
@Getter @Setter @NoArgsConstructor
public class BillEstimate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long householdId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "consumption_record_id")
    private ConsumptionRecord consumptionRecord;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tariff_plan_id")
    private TariffPlan tariffPlan;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal consumedKWh;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal energyCost;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal fixedFee;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal taxes;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private Instant generatedAt;
}
