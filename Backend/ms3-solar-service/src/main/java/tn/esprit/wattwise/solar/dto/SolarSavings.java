package tn.esprit.wattwise.solar.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

/**
 * Money saved in one month, before tax.
 * avoidedCost  = selfConsumedKWh x rate (energy not bought from STEG)
 * exportCredit = exportedKWh x rate (assumption: an exported kWh is credited at the same rate)
 */
public record SolarSavings(Long installationId, YearMonth month, BigDecimal tariffRateTND, TariffSource tariffSource,
                           BigDecimal avoidedCostTND, BigDecimal exportCreditTND, BigDecimal totalSavingsTND) {

    /** LIVE = MS2 answered. LAST_KNOWN = MS2 is down, saved rate reused. DEFAULT = MS2 never answered yet. */
    public enum TariffSource { LIVE, LAST_KNOWN, DEFAULT }

    public static SolarSavings of(SolarEnergyBalance balance, BigDecimal rate, TariffSource source) {
        BigDecimal avoided = money(balance.totalSelfConsumedKWh().multiply(rate));
        BigDecimal credit = money(balance.totalExportedKWh().multiply(rate));
        return new SolarSavings(balance.installationId(), balance.month(), rate, source, avoided, credit, avoided.add(credit));
    }

    /** 1 dinar = 1000 millimes, so 3 decimals. */
    private static BigDecimal money(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP);
    }
}
