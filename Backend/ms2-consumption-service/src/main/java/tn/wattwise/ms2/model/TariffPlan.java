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

    /** Fraction, e.g. 0.19 for 19 %. */
    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal taxRate;

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "tariff_plan_id", nullable = false)
    @OrderBy("tierOrder ASC")
    private List<TariffTier> tiers = new ArrayList<>();

    /** Tier reached by this consumption: its price is the cost of the last kWh used. */
    public TariffTier getTierForConsumption(BigDecimal kWh) {
        return tiers.stream()
                .filter(t -> t.getMaxKWh() == null || kWh.compareTo(t.getMaxKWh()) <= 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Tariff plan " + id + " has no open-ended tier"));
    }
}
