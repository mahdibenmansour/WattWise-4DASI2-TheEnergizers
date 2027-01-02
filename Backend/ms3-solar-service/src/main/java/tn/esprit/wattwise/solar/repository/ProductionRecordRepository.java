package tn.esprit.wattwise.solar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.wattwise.solar.model.ProductionRecord;
import tn.esprit.wattwise.solar.model.SolarInstallation;

import java.time.LocalDate;
import java.util.List;

public interface ProductionRecordRepository extends JpaRepository<ProductionRecord, Long> {

    boolean existsByInstallationIdAndRecordDate(Long installationId, LocalDate recordDate);

    List<ProductionRecord> findByInstallationIdAndRecordDateBetweenOrderByRecordDate(
            Long installationId, LocalDate from, LocalDate to);

    void deleteByInstallation(SolarInstallation installation);
}
