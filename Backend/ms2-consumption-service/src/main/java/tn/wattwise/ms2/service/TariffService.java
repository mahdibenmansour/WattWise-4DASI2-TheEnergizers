package tn.wattwise.ms2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.dto.TariffPlanRequest;
import tn.wattwise.ms2.dto.TariffPlanResponse;
import tn.wattwise.ms2.exception.BusinessException;
import tn.wattwise.ms2.model.TariffPlan;
import tn.wattwise.ms2.model.TariffTier;
import tn.wattwise.ms2.repository.TariffPlanRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** STEG tariff plans. MS2 is their only owner; prices are data, never constants in the code. */
@Service
@RequiredArgsConstructor
public class TariffService {

    private final TariffPlanRepository plans;

    @Transactional(readOnly = true)
    public TariffPlanResponse current() {
        LocalDate today = LocalDate.now();
        return plans.findActiveOn(today).map(TariffPlanResponse::from)
                .orElseThrow(() -> BusinessException.notFound("NO_ACTIVE_TARIFF", "No active tariff plan for " + today));
    }

    /**
     * Only one plan may apply on a given date. A new plan ends the current open-ended one the day before it starts;
     * any other overlap is refused.
     */
    @Transactional
    public TariffPlanResponse create(TariffPlanRequest request) {
        if (request.effectiveTo() != null && request.effectiveTo().isBefore(request.effectiveFrom())) {
            throw BusinessException.badRequest("INVALID_DATES", "effectiveTo is before effectiveFrom");
        }
        checkTiers(request.tiers());

        for (TariffPlan existing : plans.findByActiveTrueOrderByEffectiveFromAsc()) {
            if (!overlaps(existing, request)) continue;
            if (existing.getEffectiveTo() == null && existing.getEffectiveFrom().isBefore(request.effectiveFrom())) {
                existing.setEffectiveTo(request.effectiveFrom().minusDays(1));
            } else {
                throw BusinessException.conflict("TARIFF_DATES_OVERLAP",
                        "Dates overlap with tariff plan '" + existing.getName() + "'");
            }
        }

        TariffPlan plan = new TariffPlan();
        plan.setName(request.name());
        plan.setFixedFee(request.fixedFee());
        plan.setTaxRate(request.taxRate());
        plan.setEffectiveFrom(request.effectiveFrom());
        plan.setEffectiveTo(request.effectiveTo());
        if (request.pricingMode() != null) plan.setPricingMode(request.pricingMode());
        for (TariffPlanRequest.Tier t : request.tiers()) {
            TariffTier tier = new TariffTier();
            tier.setTierOrder(plan.getTiers().size() + 1);
            tier.setMinKWh(t.minKWh());
            tier.setMaxKWh(t.maxKWh());
            tier.setPricePerKWh(t.pricePerKWh());
            tier.setEnergyTaxRate(t.energyTaxRate());
            tier.setSurchargePerKWh(t.surchargePerKWh());
            plan.getTiers().add(tier);
        }
        return TariffPlanResponse.from(plans.save(plan));
    }

    private static boolean overlaps(TariffPlan a, TariffPlanRequest b) {
        return (b.effectiveTo() == null || !a.getEffectiveFrom().isAfter(b.effectiveTo()))
                && (a.getEffectiveTo() == null || !a.getEffectiveTo().isBefore(b.effectiveFrom()));
    }

    /** Tiers must cover every kWh from 0 to infinity exactly once, otherwise bills would be wrong. */
    private static void checkTiers(List<TariffPlanRequest.Tier> tiers) {
        BigDecimal expectedMin = BigDecimal.ZERO;
        for (TariffPlanRequest.Tier tier : tiers) {
            if (expectedMin == null || tier.minKWh().compareTo(expectedMin) != 0
                    || (tier.maxKWh() != null && tier.maxKWh().compareTo(tier.minKWh()) <= 0)) {
                throw invalidTiers();
            }
            expectedMin = tier.maxKWh();
        }
        if (expectedMin != null) throw invalidTiers();
    }

    private static BusinessException invalidTiers() {
        return BusinessException.badRequest("INVALID_TIERS", "Tiers must start at 0, follow each other without "
                + "holes (minKWh = previous maxKWh) and only the last one has no maxKWh");
    }
}
