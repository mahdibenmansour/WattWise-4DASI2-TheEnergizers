package tn.wattwise.ms2.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Rule-based forecast of the next month: the mean of the moving average (stable) and the linear trend (reacts to
 * a rise or a fall). Confidence is 1 - (standard deviation / average), kept between 0 and 1.
 */
public final class ForecastCalculator {

    public record Prediction(BigDecimal kWh, BigDecimal confidence) {
    }

    private ForecastCalculator() {
    }

    /** @param history monthly kWh, oldest first, at least 2 values */
    public static Prediction nextMonth(List<BigDecimal> history) {
        int n = history.size();
        double average = history.stream().mapToDouble(BigDecimal::doubleValue).average().orElseThrow();
        double middle = (n - 1) / 2.0;
        double covariance = 0, varianceX = 0, varianceY = 0;
        for (int x = 0; x < n; x++) {
            double dy = history.get(x).doubleValue() - average;
            covariance += (x - middle) * dy;
            varianceX += (x - middle) * (x - middle);
            varianceY += dy * dy;
        }
        double trend = average + covariance / varianceX * (n - middle);
        double predicted = Math.max(0, (average + trend) / 2);
        double confidence = average == 0 ? 1 : Math.max(0, 1 - Math.sqrt(varianceY / n) / average);
        return new Prediction(BigDecimal.valueOf(predicted).setScale(3, RoundingMode.HALF_UP),
                BigDecimal.valueOf(confidence).setScale(2, RoundingMode.HALF_UP));
    }
}
