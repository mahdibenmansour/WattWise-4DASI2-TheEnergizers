package tn.wattwise.ms2.service;

import tn.wattwise.ms2.dto.BillResponse.TierCost;
import tn.wattwise.ms2.model.TariffPlan;
import tn.wattwise.ms2.model.TariffTier;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Bill = energy + fixedFee + taxes, in TND rounded to the millime.
 * Taxes = VAT on the fixed fee + VAT on the energy + surcharges per kWh (no VAT on the surcharges).
 */
public final class BillCalculator {

    public record Bill(List<TierCost> tiers, BigDecimal energyCost, BigDecimal fixedFee, BigDecimal taxes, BigDecimal total) {
    }

    private BillCalculator() {
    }

    public static Bill calculate(BigDecimal kWh, TariffPlan plan) {
        List<TierCost> tiers = plan.getTiers().stream()
                .filter(t -> plan.kWhBilledIn(t, kWh).signum() > 0)
                .map(t -> new TierCost(t.getTierOrder(), plan.kWhBilledIn(t, kWh),
                        money(plan.kWhBilledIn(t, kWh).multiply(t.getPricePerKWh()))))
                .toList();
        BigDecimal energy = money(tiers.stream().map(TierCost::cost).reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal fixedFee = money(plan.getFixedFee());
        BigDecimal taxes = fixedFee.multiply(plan.getTaxRate());
        for (TariffTier tier : plan.getTiers()) {
            BigDecimal billed = plan.kWhBilledIn(tier, kWh);
            BigDecimal vat = tier.getEnergyTaxRate() == null ? plan.getTaxRate() : tier.getEnergyTaxRate();
            BigDecimal surcharge = tier.getSurchargePerKWh() == null ? BigDecimal.ZERO : tier.getSurchargePerKWh();
            taxes = taxes.add(money(billed.multiply(tier.getPricePerKWh())).multiply(vat)).add(billed.multiply(surcharge));
        }
        taxes = money(taxes);
        return new Bill(tiers, energy, fixedFee, taxes, energy.add(fixedFee).add(taxes));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }
}
