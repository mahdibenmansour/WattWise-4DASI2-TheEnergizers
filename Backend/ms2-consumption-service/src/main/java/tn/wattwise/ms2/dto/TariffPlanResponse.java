package tn.wattwise.ms2.dto;

import tn.wattwise.ms2.model.PricingMode;
import tn.wattwise.ms2.model.TariffPlan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TariffPlanResponse(Long id, String name, BigDecimal fixedFee, BigDecimal taxRate,
                                 LocalDate effectiveFrom, LocalDate effectiveTo, PricingMode pricingMode, List<Tier> tiers) {

    public record Tier(int tierOrder, BigDecimal minKWh, BigDecimal maxKWh, BigDecimal pricePerKWh,
                       BigDecimal energyTaxRate, BigDecimal surchargePerKWh) {
    }

    public static TariffPlanResponse from(TariffPlan p) {
        return new TariffPlanResponse(p.getId(), p.getName(), p.getFixedFee(), p.getTaxRate(),
                p.getEffectiveFrom(), p.getEffectiveTo(), p.getPricingMode(),
                p.getTiers().stream()
                        .map(t -> new Tier(t.getTierOrder(), t.getMinKWh(), t.getMaxKWh(), t.getPricePerKWh(),
                                t.getEnergyTaxRate(), t.getSurchargePerKWh()))
                        .toList());
    }
}
