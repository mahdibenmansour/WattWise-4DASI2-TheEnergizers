package tn.wattwise.ms2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** STEG price grid, valid from effectiveFrom to effectiveTo (null = until further notice). */
@Entity
@Table(name = "tariff_plans")
@Getter @Setter @NoArgsConstructor
public class TariffPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** Monthly fixed fee in TND. */
    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal fixedFee;

    /** VAT on the fixed fee, and on the energy of the tiers without their own rate. Fraction: 0.19 for 19 %. */
    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal taxRate;

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    /** Null on the plans saved before this column existed: they are PROGRESSIVE. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PricingMode pricingMode = PricingMode.PROGRESSIVE;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "tariff_plan_id", nullable = false)
    @OrderBy("tierOrder ASC")
    private List<TariffTier> tiers = new ArrayList<>();

    public PricingMode getPricingMode() {
        return pricingMode == null ? PricingMode.PROGRESSIVE : pricingMode;
    }

    /** Part of the consumption billed at the price of this tier. */
    public BigDecimal kWhBilledIn(TariffTier tier, BigDecimal kWh) {
        if (getPricingMode() == PricingMode.PROGRESSIVE) return tier.kWhInTier(kWh);
        return tier == getTierForConsumption(kWh) ? kWh : BigDecimal.ZERO;
    }

    /** Tier reached by this consumption: its price is the cost of the last kWh used. */
    public TariffTier getTierForConsumption(BigDecimal kWh) {
        return tiers.stream()
                .filter(t -> t.getMaxKWh() == null || kWh.compareTo(t.getMaxKWh()) <= 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Tariff plan " + id + " has no open-ended tier"));
    }
}
