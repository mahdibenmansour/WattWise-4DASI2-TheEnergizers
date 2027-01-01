package tn.wattwise.ms2.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tn.wattwise.ms2.model.MeterRef;

import java.util.List;
import java.util.Optional;

public interface MeterRefRepository extends JpaRepository<MeterRef, Long> {

    boolean existsByHouseholdId(Long householdId);

    /** Locks the meter row, so two readings of the same meter are handled one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MeterRef m where m.meterId = :meterId")
    Optional<MeterRef> lockMeter(Long meterId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MeterRef m where m.householdId = :householdId order by m.meterId")
    List<MeterRef> lockHousehold(Long householdId);
}
