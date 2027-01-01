package tn.wattwise.ms2.service;

import tn.wattwise.ms2.dto.BillResponse.TierCost;
import tn.wattwise.ms2.model.TariffPlan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Bill = sum(kWh in tier x pricePerKWh) + fixedFee + taxes, in TND rounded to the millime. */
public final class BillCalculator {

    public record Bill(List<TierCost> tiers, BigDecimal energyCost, BigDecimal fixedFee, BigDecimal taxes, BigDecimal total) {
    }

    private BillCalculator() {
    }

    public static Bill calculate(BigDecimal kWh, TariffPlan plan) {
        List<TierCost> tiers = plan.getTiers().stream()
                .filter(t -> t.kWhInTier(kWh).signum() > 0)
                .map(t -> new TierCost(t.getTierOrder(), t.kWhInTier(kWh),
                        money(t.kWhInTier(kWh).multiply(t.getPricePerKWh()))))
                .toList();
        BigDecimal energy = money(tiers.stream().map(TierCost::cost).reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal fixedFee = money(plan.getFixedFee());
        BigDecimal taxes = money(energy.add(fixedFee).multiply(plan.getTaxRate()));
        return new Bill(tiers, energy, fixedFee, taxes, energy.add(fixedFee).add(taxes));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }
}
