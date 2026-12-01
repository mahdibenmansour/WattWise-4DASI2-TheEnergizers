package tn.esprit.wattwise.outage.service;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.stereotype.Service;
import tn.esprit.wattwise.outage.dto.OutageReportRequest;
import tn.esprit.wattwise.outage.dto.OutageReportResponse;
import tn.esprit.wattwise.outage.exception.OutageAlreadyRestoredException;
import tn.esprit.wattwise.outage.exception.OutageReportNotFoundException;
import tn.esprit.wattwise.outage.model.OutageReport;
import tn.esprit.wattwise.outage.model.OutageStatus;
import tn.esprit.wattwise.outage.repository.OutageReportRepository;

import java.time.Instant;
import java.util.List;

/**
 * Business logic of MS6. The controller only handles HTTP; every rule
 * (default dates, status changes, "not found", "already restored") lives here.
 */
@Service
public class OutageReportService {

    private final OutageReportRepository repository;

    // Constructor injection: Spring passes the repository in automatically.
    public OutageReportService(OutageReportRepository repository) {
        this.repository = repository;
    }

    /** Creates a new ACTIVE report. */
    public OutageReportResponse create(OutageReportRequest request) {
        OutageReport report = new OutageReport();
        report.setHouseholdId(request.householdId());
        report.setLocation(toPoint(request));
        report.setStartedAt(request.startedAt() != null ? request.startedAt() : Instant.now());
        report.setComment(request.comment());
        report.setStatus(OutageStatus.ACTIVE);
        report.setCreatedAt(Instant.now());
        return OutageReportResponse.from(repository.save(report));
    }

    /** Lists all reports, or only those of one household when householdId is given. */
    public List<OutageReportResponse> findAll(Long householdId) {
        List<OutageReport> reports = (householdId == null)
                ? repository.findAll(Sort.by(Sort.Direction.DESC, "startedAt"))
                : repository.findByHouseholdIdOrderByStartedAtDesc(householdId);
        return reports.stream().map(OutageReportResponse::from).toList();
    }

    public OutageReportResponse findById(String id) {
        return OutageReportResponse.from(getOrThrow(id));
    }

    /** Updates the editable fields. Status and restoredAt only change through restore(). */
    public OutageReportResponse update(String id, OutageReportRequest request) {
        OutageReport report = getOrThrow(id);
        report.setHouseholdId(request.householdId());
        report.setLocation(toPoint(request));
        if (request.startedAt() != null) {
            report.setStartedAt(request.startedAt());
        }
        report.setComment(request.comment());
        return OutageReportResponse.from(repository.save(report));
    }

    public void delete(String id) {
        // Check first so a missing id gives 404 instead of silently doing nothing
        OutageReport report = getOrThrow(id);
        repository.delete(report);
    }

    /** Marks the power as back. Fails with 409 if it was already restored. */
    public OutageReportResponse restore(String id) {
        OutageReport report = getOrThrow(id);
        if (report.getStatus() == OutageStatus.RESTORED) {
            throw new OutageAlreadyRestoredException(id);
        }
        report.setStatus(OutageStatus.RESTORED);
        report.setRestoredAt(Instant.now());
        return OutageReportResponse.from(repository.save(report));
    }

    /** Power cuts still in progress, newest first. */
    public List<OutageReportResponse> findActive() {
        return repository.findByStatusOrderByStartedAtDesc(OutageStatus.ACTIVE)
                .stream().map(OutageReportResponse::from).toList();
    }

    private OutageReport getOrThrow(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new OutageReportNotFoundException(id));
    }

    // GeoJSON expects (x = longitude, y = latitude), the opposite of the usual "lat, lng" order.
    private GeoJsonPoint toPoint(OutageReportRequest request) {
        return new GeoJsonPoint(request.longitude(), request.latitude());
    }
}
