package tn.wattwise.ms5.service;

import tn.wattwise.ms5.model.ForecastSource;

public record Forecast(double kwh, double tariffTnd, ForecastSource source) {
}
