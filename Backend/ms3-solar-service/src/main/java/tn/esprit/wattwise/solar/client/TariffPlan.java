package tn.esprit.wattwise.solar.client;

import java.math.BigDecimal;
import java.util.List;

/** Only the fields MS3 needs from MS2's answer. The others are ignored, so MS2 can add fields freely. */
public record TariffPlan(Long id, List<Tier> tiers) {

    /** Price of one kWh when the month's consumption is above minKWh and up to maxKWh (null = no limit). */
    public record Tier(BigDecimal minKWh, BigDecimal maxKWh, BigDecimal pricePerKWh) {

        boolean contains(BigDecimal kWh) {
            return kWh.compareTo(minKWh) > 0 && (maxKWh == null || kWh.compareTo(maxKWh) <= 0);
        }
    }

    public BigDecimal priceFor(BigDecimal monthlyKWh) {
        return tiers.stream().filter(tier -> tier.contains(monthlyKWh)).findFirst()
                .map(Tier::pricePerKWh)
                .orElseThrow(() -> new IllegalStateException("No tier for " + monthlyKWh + " kWh"));
    }
}
