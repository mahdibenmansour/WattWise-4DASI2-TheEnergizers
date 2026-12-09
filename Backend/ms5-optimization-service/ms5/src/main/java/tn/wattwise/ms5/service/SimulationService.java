package tn.wattwise.ms5.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.dto.SimulationRequest;
import tn.wattwise.ms5.model.SavingsSimulation;
import tn.wattwise.ms5.repository.SimulationRepository;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SimulationService {

    private final ForecastService forecasts;
    private final SimulationRepository repository;

    public SavingsSimulation simulate(SimulationRequest request) {
        Forecast forecast = forecasts.forecast(request.householdId());
        double projected = forecast.kwh() * (1 - request.reductionPercent() / 100);
        double savingsTnd = (forecast.kwh() - projected) * forecast.tariffTnd();
        return repository.save(SavingsSimulation.builder()
                .householdId(request.householdId()).applianceId(request.applianceId())
                .scenario(request.scenario())
                .currentKwh(round(forecast.kwh())).projectedKwh(round(projected))
                .estimatedSavingsTnd(round(savingsTnd))
                .forecastSource(forecast.source())
                .createdAt(Instant.now())
                .build());
    }

    public List<SavingsSimulation> list(String householdId) {
        return repository.findByHouseholdIdOrderByCreatedAtDesc(householdId);
    }

    private static double round(double value) {
        return Math.round(value * 1000) / 1000.0;
    }
}
