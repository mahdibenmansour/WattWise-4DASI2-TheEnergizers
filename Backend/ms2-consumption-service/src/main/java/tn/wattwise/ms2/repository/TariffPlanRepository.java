package tn.wattwise.ms2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.wattwise.ms2.model.TariffPlan;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TariffPlanRepository extends JpaRepository<TariffPlan, Long> {

    @Query("""
            select p from TariffPlan p where p.active = true and p.effectiveFrom <= :date
            and (p.effectiveTo is null or p.effectiveTo >= :date)""")
    Optional<TariffPlan> findActiveOn(LocalDate date);

    List<TariffPlan> findByActiveTrueOrderByEffectiveFromAsc();
}
