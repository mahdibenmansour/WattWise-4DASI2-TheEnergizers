package tn.esprit.wattwise.solar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.wattwise.solar.dto.*;
import tn.esprit.wattwise.solar.exception.BusinessException;
import tn.esprit.wattwise.solar.messaging.SolarEventPublisher;
import tn.esprit.wattwise.solar.model.InstallationStatus;
import tn.esprit.wattwise.solar.model.ProductionRecord;
import tn.esprit.wattwise.solar.model.RecordSource;
import tn.esprit.wattwise.solar.model.SolarInstallation;
import tn.esprit.wattwise.solar.repository.HouseholdRefRepository;
import tn.esprit.wattwise.solar.repository.ProductionRecordRepository;
import tn.esprit.wattwise.solar.repository.SolarInstallationRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** The business rules of MS3. */
@Service
@RequiredArgsConstructor
public class SolarService {

    private final SolarInstallationRepository installations;
    private final ProductionRecordRepository records;
    private final HouseholdRefRepository households;
    private final SolarEventPublisher events;
    private final TariffService tariffs;

    // ---------- Installations ----------

    @Transactional
    public InstallationResponse create(InstallationRequest request) {
        return save(new SolarInstallation(), request);
    }

    @Transactional
    public InstallationResponse update(Long id, InstallationRequest request) {
        SolarInstallation installation = find(id);
        if (!installation.getHouseholdId().equals(request.householdId())) {
            throw BusinessException.conflict("HOUSEHOLD_CHANGED", "An installation cannot move to another household");
        }
        return save(installation, request);
    }

    private InstallationResponse save(SolarInstallation installation, InstallationRequest request) {
        if (!households.existsById(request.householdId())) {
            throw BusinessException.notFound("HOUSEHOLD_NOT_FOUND", "Household " + request.householdId() + " is unknown");
        }
        installation.setHouseholdId(request.householdId());
        installation.setName(request.name());
        installation.setInstallationDate(request.installationDate());
        installation.setGridConnected(request.gridConnected() == null || request.gridConnected());
        installation.replacePanels(request.panels().stream().map(InstallationRequest.Panel::toEntity).toList());
        return InstallationResponse.from(installations.save(installation));
    }

    @Transactional(readOnly = true)
    public InstallationResponse get(Long id) {
        return InstallationResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<InstallationResponse> listForHousehold(Long householdId) {
        return installations.findByHouseholdIdOrderById(householdId).stream().map(InstallationResponse::from).toList();
    }

    @Transactional
    public InstallationResponse changeStatus(Long id, InstallationStatus status) {
        SolarInstallation installation = find(id);
        installation.setStatus(status);
        return InstallationResponse.from(installation);
    }

    // ---------- Production ----------

    /** The record and its event are saved in one transaction: both are kept, or neither. */
    @Transactional
    public ProductionResponse recordProduction(Long id, ProductionRequest request) {
        SolarInstallation installation = find(id);
        if (installation.getStatus() != InstallationStatus.ACTIVE) {
            throw BusinessException.conflict("INSTALLATION_NOT_ACTIVE", "This installation is " + installation.getStatus());
        }
        if (request.recordDate().isBefore(installation.getInstallationDate())) {
            throw BusinessException.badRequest("DATE_BEFORE_INSTALLATION", "The panels were not installed yet on this date");
        }
        if (request.selfConsumedKWh().add(request.exportedKWh()).compareTo(request.producedKWh()) > 0) {
            throw BusinessException.badRequest("ENERGY_MISMATCH",
                    "selfConsumedKWh + exportedKWh must not exceed producedKWh");
        }
        if (request.exportedKWh().signum() > 0 && !installation.getGridConnected()) {
            throw BusinessException.badRequest("NOT_GRID_CONNECTED", "This installation cannot export to the grid");
        }
        if (records.existsByInstallationIdAndRecordDate(id, request.recordDate())) {
            throw BusinessException.conflict("DAY_ALREADY_RECORDED", "Production of " + request.recordDate() + " already exists");
        }

        ProductionRecord record = new ProductionRecord();
        record.setInstallation(installation);
        record.setRecordDate(request.recordDate());
        record.setProducedKWh(request.producedKWh());
        record.setSelfConsumedKWh(request.selfConsumedKWh());
        record.setExportedKWh(request.exportedKWh());
        record.setSource(request.source() == null ? RecordSource.MANUAL : request.source());
        records.save(record);
        events.productionRecorded(record);
        return ProductionResponse.from(record);
    }

    @Transactional(readOnly = true)
    public List<ProductionResponse> production(Long id, LocalDate from, LocalDate to) {
        find(id);
        if (from.isAfter(to)) {
            throw BusinessException.badRequest("INVALID_PERIOD", "'from' must not be after 'to'");
        }
        return records.findByInstallationIdAndRecordDateBetweenOrderByRecordDate(id, from, to).stream()
                .map(ProductionResponse::from).toList();
    }

    // ---------- Results ----------

    public SolarEnergyBalance balance(Long id, YearMonth month) {
        find(id);
        return SolarEnergyBalance.of(id, month,
                records.findByInstallationIdAndRecordDateBetweenOrderByRecordDate(id, month.atDay(1), month.atEndOfMonth()));
    }

    /** No transaction here: a database connection must not stay open while we wait for MS2. */
    public SolarSavings savings(Long id, YearMonth month) {
        SolarEnergyBalance balance = balance(id, month);
        TariffService.Rate rate = tariffs.currentRate();
        return SolarSavings.of(balance, rate.perKWh(), rate.source());
    }

    private SolarInstallation find(Long id) {
        return installations.findById(id).orElseThrow(() ->
                BusinessException.notFound("INSTALLATION_NOT_FOUND", "Installation " + id + " not found"));
    }
}
