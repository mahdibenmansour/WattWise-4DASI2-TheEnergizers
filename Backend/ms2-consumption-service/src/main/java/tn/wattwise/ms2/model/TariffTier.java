package tn.wattwise.ms2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** One price band of a tariff plan: from minKWh to maxKWh (null = no upper limit). */
@Entity
@Table(name = "tariff_tiers")
@Getter @Setter @NoArgsConstructor
public class TariffTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer tierOrder;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal minKWh;

    @Column(precision = 14, scale = 3)
    private BigDecimal maxKWh;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal pricePerKWh;

    /** VAT on the energy of this tier, as a fraction. Null = the plan's taxRate. */
    @Column(precision = 6, scale = 4)
    private BigDecimal energyTaxRate;

    /** Taxes per kWh (municipal surtax, energy transition fund) in TND. Null = none. */
    @Column(precision = 10, scale = 4)
    private BigDecimal surchargePerKWh;

    /** Part of the given consumption that falls inside this tier. */
    public BigDecimal kWhInTier(BigDecimal consumedKWh) {
        BigDecimal top = maxKWh == null ? consumedKWh : consumedKWh.min(maxKWh);
        return top.subtract(minKWh).max(BigDecimal.ZERO);
    }
}
