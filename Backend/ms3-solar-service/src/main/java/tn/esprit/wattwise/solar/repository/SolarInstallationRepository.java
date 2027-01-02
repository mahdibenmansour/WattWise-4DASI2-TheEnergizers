package tn.esprit.wattwise.solar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.wattwise.solar.model.SolarInstallation;

import java.util.List;

public interface SolarInstallationRepository extends JpaRepository<SolarInstallation, Long> {

    List<SolarInstallation> findByHouseholdIdOrderById(Long householdId);
}
