package tn.wattwise.ms2;

import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tn.wattwise.ms2.config.OfficialTariff;
import tn.wattwise.ms2.model.TariffPlan;
import tn.wattwise.ms2.model.TariffTier;
import tn.wattwise.ms2.service.BillCalculator;
import tn.wattwise.ms2.service.ConsumptionCalculator;
import tn.wattwise.ms2.service.ForecastCalculator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/** The business formulas, without Spring or database. */
class CalculatorsTest {

    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);

    @Test
    void monthReadOnItsLastDaysIsTheSimpleDifference() {
        var c = ConsumptionCalculator.monthly(readings("2026-09-30", "1000", "2026-10-31", "1412.5"), OCTOBER).orElseThrow();
        assertThat(c.kWh()).isEqualByComparingTo("412.5");
        assertThat(c.start()).isEqualTo("2026-10-01");
        assertThat(c.end()).isEqualTo("2026-10-31");
        assertThat(c.complete()).isTrue();
    }

    @Test
    void readingsInTheMiddleOfMonthsAreSharedByDay() {
        // 10 kWh per day from 15 September to 15 November
        var readings = readings("2026-09-15", "0", "2026-11-15", "610");
        assertThat(ConsumptionCalculator.monthly(readings, OCTOBER).orElseThrow().kWh()).isEqualByComparingTo("310");
        var november = ConsumptionCalculator.monthly(readings, OCTOBER.plusMonths(1)).orElseThrow();
        assertThat(november.kWh()).isEqualByComparingTo("150");
        assertThat(november.complete()).isFalse();
    }

    @Test
    void oneReadingIsNotEnough() {
        var one = new TreeMap<>(java.util.Map.of(LocalDate.parse("2026-10-10"), BigDecimal.TEN));
        assertThat(ConsumptionCalculator.monthly(one, OCTOBER)).isEmpty();
    }

    @Test
    void billAddsTiersFixedFeeAndTaxes() {
        // 100 x 0.1 + 200 x 0.2 + 50 x 0.35 = 67.5 ; (67.5 + 5) x 19 % = 13.775
        var bill = BillCalculator.calculate(new BigDecimal("350"), plan());
        assertThat(bill.tiers()).hasSize(3);
        assertThat(bill.energyCost()).isEqualByComparingTo("67.5");
        assertThat(bill.taxes()).isEqualByComparingTo("13.775");
        assertThat(bill.total()).isEqualByComparingTo("86.275");
    }

    /** Totals worked out by hand from the grid published on steg.com.tn. */
    @ParameterizedTest
    @CsvSource({
            "0,0,1.666",        // 2 kVA x 0.700 + 19 %
            "50,3.1,5.233",
            "100,9.6,12.438",
            "200,35.2,41.33",
            "300,65.4,74.644",  // every kWh at 0.218, VAT 7 %
            "350,119.35,140.032", // every kWh at 0.341, VAT 13 %
            "600,248.4,288.358"})
    void officialStegGrid(BigDecimal kWh, BigDecimal energy, BigDecimal total) throws Exception {
        TariffPlan steg;
        try (var json = getClass().getResourceAsStream("/" + OfficialTariff.FILE)) {
            steg = new ObjectMapper().findAndRegisterModules().readValue(json, TariffPlan.class);
        }
        for (int i = 0; i < steg.getTiers().size(); i++) steg.getTiers().get(i).setTierOrder(i + 1);
        var bill = BillCalculator.calculate(kWh, steg);
        assertThat(bill.energyCost()).isEqualByComparingTo(energy);
        assertThat(bill.total()).isEqualByComparingTo(total);
        assertThat(bill.tiers()).hasSize(kWh.signum());
    }

    @Test
    void tierLimitBelongsToTheLowerTier() {
        assertThat(BillCalculator.calculate(new BigDecimal("100"), plan()).tiers()).hasSize(1);
        assertThat(BillCalculator.calculate(BigDecimal.ZERO, plan()).total()).isEqualByComparingTo("5.95");
    }

    @Test
    void forecastFollowsTheTrendAndStableHistoryIsTrusted() {
        // average 110, trend 130 -> 120
        assertThat(ForecastCalculator.nextMonth(decimals("100", "110", "120")).kWh()).isEqualByComparingTo("120");
        var stable = ForecastCalculator.nextMonth(decimals("200", "200", "200"));
        assertThat(stable.kWh()).isEqualByComparingTo("200");
        assertThat(stable.confidence()).isEqualByComparingTo("1");
        assertThat(ForecastCalculator.nextMonth(decimals("900", "10", "0")).kWh()).isNotNegative();
    }

    private static List<BigDecimal> decimals(String... values) {
        return java.util.Arrays.stream(values).map(BigDecimal::new).toList();
    }

    private static TreeMap<LocalDate, BigDecimal> readings(String d1, String v1, String d2, String v2) {
        var map = new TreeMap<LocalDate, BigDecimal>();
        map.put(LocalDate.parse(d1), new BigDecimal(v1));
        map.put(LocalDate.parse(d2), new BigDecimal(v2));
        return map;
    }

    private static TariffPlan plan() {
        TariffPlan plan = new TariffPlan();
        plan.setFixedFee(new BigDecimal("5"));
        plan.setTaxRate(new BigDecimal("0.19"));
        plan.getTiers().addAll(List.of(tier(1, "0", "100", "0.1"), tier(2, "100", "300", "0.2"), tier(3, "300", null, "0.35")));
        return plan;
    }

    private static TariffTier tier(int order, String min, String max, String price) {
        TariffTier t = new TariffTier();
        t.setTierOrder(order);
        t.setMinKWh(new BigDecimal(min));
        t.setMaxKWh(max == null ? null : new BigDecimal(max));
        t.setPricePerKWh(new BigDecimal(price));
        return t;
    }
}
