package tn.wattwise.ms2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.wattwise.ms2.model.ConsumptionForecast;

import java.time.LocalDate;
import java.util.Optional;

public interface ConsumptionForecastRepository extends JpaRepository<ConsumptionForecast, Long> {

    Optional<ConsumptionForecast> findByMeterIdAndForecastPeriod(Long meterId, LocalDate forecastPeriod);

    void deleteByHouseholdId(Long householdId);
}
