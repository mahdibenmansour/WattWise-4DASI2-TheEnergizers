package tn.wattwise.ms2.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.wattwise.ms2.model.ConsumptionRecord;
import tn.wattwise.ms2.model.PeriodType;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ConsumptionRecordRepository extends JpaRepository<ConsumptionRecord, Long> {

    /** The record of a meter for one day or one month: its end always falls inside that period. */
    Optional<ConsumptionRecord> findByMeterIdAndPeriodTypeAndPeriodEndBetween(
            Long meterId, PeriodType periodType, LocalDate first, LocalDate last);

    List<ConsumptionRecord> findByHouseholdIdAndPeriodTypeAndPeriodEndBetween(
            Long householdId, PeriodType periodType, LocalDate first, LocalDate last);

    List<ConsumptionRecord> findByMeterIdAndPeriodTypeAndCompleteTrueOrderByPeriodEndDesc(
            Long meterId, PeriodType periodType, Limit limit);

    @Query("""
            select r from ConsumptionRecord r where r.householdId = :householdId and r.periodType = :periodType
            and (:from is null or r.periodEnd >= :from) and (:to is null or r.periodStart <= :to)
            order by r.periodEnd desc, r.meterId""")
    Page<ConsumptionRecord> search(Long householdId, PeriodType periodType, LocalDate from, LocalDate to, Pageable pageable);

    void deleteByHouseholdId(Long householdId);
}
