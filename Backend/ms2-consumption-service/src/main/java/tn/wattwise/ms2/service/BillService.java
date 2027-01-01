package tn.wattwise.ms2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.dto.BillResponse;
import tn.wattwise.ms2.dto.PageResponse;
import tn.wattwise.ms2.exception.BusinessException;
import tn.wattwise.ms2.model.*;
import tn.wattwise.ms2.repository.*;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class BillService {

    private final BillEstimateRepository bills;
    private final ConsumptionRecordRepository records;
    private final TariffPlanRepository plans;

    /** Applies the tariff that was valid at the end of the period, not today's. */
    @Transactional
    public BillResponse estimate(Long consumptionRecordId) {
        ConsumptionRecord record = records.findById(consumptionRecordId)
                .orElseThrow(() -> BusinessException.notFound("CONSUMPTION_RECORD_NOT_FOUND",
                        "Consumption record " + consumptionRecordId + " does not exist"));
        if (record.getPeriodType() != PeriodType.MONTHLY) {
            throw BusinessException.unprocessable("RECORD_NOT_MONTHLY",
                    "Tariff tiers are monthly: a bill needs a MONTHLY consumption record");
        }
        TariffPlan plan = plans.findActiveOn(record.getPeriodEnd())
                .orElseThrow(() -> BusinessException.unprocessable("NO_ACTIVE_TARIFF",
                        "No active tariff plan for " + record.getPeriodEnd()));

        BillCalculator.Bill bill = BillCalculator.calculate(record.getConsumedKWh(), plan);
        BillEstimate estimate = new BillEstimate();
        estimate.setHouseholdId(record.getHouseholdId());
        estimate.setConsumptionRecord(record);
        estimate.setTariffPlan(plan);
        estimate.setConsumedKWh(record.getConsumedKWh());
        estimate.setEnergyCost(bill.energyCost());
        estimate.setFixedFee(bill.fixedFee());
        estimate.setTaxes(bill.taxes());
        estimate.setTotalAmount(bill.total());
        estimate.setGeneratedAt(Instant.now());
        return toResponse(bills.save(estimate));
    }

    @Transactional(readOnly = true)
    public PageResponse<BillResponse> list(Long householdId, int page, int size) {
        return PageResponse.of(bills.findByHouseholdIdOrderByGeneratedAtDescIdDesc(householdId, PageRequest.of(page, size)),
                BillService::toResponse);
    }

    private static BillResponse toResponse(BillEstimate b) {
        ConsumptionRecord record = b.getConsumptionRecord();
        return new BillResponse(b.getId(), b.getHouseholdId(), record.getId(), record.getPeriodStart(), record.getPeriodEnd(),
                b.getConsumedKWh(), b.getEnergyCost(), b.getFixedFee(), b.getTaxes(), b.getTotalAmount(),
                BillCalculator.calculate(b.getConsumedKWh(), b.getTariffPlan()).tiers(),
                b.getTariffPlan().getName(), b.getGeneratedAt());
    }
}
