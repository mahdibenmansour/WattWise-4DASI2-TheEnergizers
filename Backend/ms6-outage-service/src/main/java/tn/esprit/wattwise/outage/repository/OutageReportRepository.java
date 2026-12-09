package tn.esprit.wattwise.outage.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.wattwise.outage.model.OutageReport;
import tn.esprit.wattwise.outage.model.OutageStatus;

import java.util.List;

/**
 * Data access for outage reports. Spring Data generates the implementation:
 * save, findById, findAll, deleteById... come from MongoRepository, and the
 * methods below are turned into MongoDB queries from their names.
 */
public interface OutageReportRepository extends MongoRepository<OutageReport, String> {

    /** All reports of one household, newest first. */
    List<OutageReport> findByHouseholdIdOrderByStartedAtDesc(Long householdId);

    /** All reports with a given status, newest first (used for GET /active). */
    List<OutageReport> findByStatusOrderByStartedAtDesc(OutageStatus status);

    /** Number of reports with a given status (used by the outage_reports_active metric). */
    long countByStatus(OutageStatus status);
}
