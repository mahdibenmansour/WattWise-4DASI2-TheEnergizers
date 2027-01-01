package tn.esprit.wattwise.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.wattwise.household.model.Household;

public interface HouseholdRepository extends JpaRepository<Household, Long> {
}
