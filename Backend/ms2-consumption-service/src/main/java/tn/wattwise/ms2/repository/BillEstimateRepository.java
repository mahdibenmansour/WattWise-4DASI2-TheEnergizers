package tn.wattwise.ms2.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.wattwise.ms2.model.BillEstimate;

public interface BillEstimateRepository extends JpaRepository<BillEstimate, Long> {

    Page<BillEstimate> findByHouseholdIdOrderByGeneratedAtDescIdDesc(Long householdId, Pageable pageable);

    void deleteByHouseholdId(Long householdId);
}
