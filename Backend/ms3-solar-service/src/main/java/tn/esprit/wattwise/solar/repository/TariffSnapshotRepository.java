package tn.esprit.wattwise.solar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.wattwise.solar.model.TariffSnapshot;

public interface TariffSnapshotRepository extends JpaRepository<TariffSnapshot, Long> {
}
