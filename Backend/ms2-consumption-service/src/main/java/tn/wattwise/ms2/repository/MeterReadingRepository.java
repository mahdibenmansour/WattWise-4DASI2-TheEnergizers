package tn.wattwise.ms2.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.wattwise.ms2.model.MeterReading;

import java.time.LocalDate;
import java.util.List;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {

    List<MeterReading> findByMeterIdOrderByReadingDateAsc(Long meterId);

    @Query("""
            select r from MeterReading r where r.householdId = :householdId
            and (:from is null or r.readingDate >= :from) and (:to is null or r.readingDate <= :to)
            order by r.readingDate desc, r.meterId""")
    Page<MeterReading> search(Long householdId, LocalDate from, LocalDate to, Pageable pageable);

    void deleteByHouseholdId(Long householdId);
}
