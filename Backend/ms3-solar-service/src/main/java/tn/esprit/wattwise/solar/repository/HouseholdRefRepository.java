package tn.esprit.wattwise.solar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.wattwise.solar.model.HouseholdRef;

public interface HouseholdRefRepository extends JpaRepository<HouseholdRef, Long> {
}
