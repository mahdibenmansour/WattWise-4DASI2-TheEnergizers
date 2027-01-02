package tn.esprit.wattwise.solar.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/** The last electricity rate received from MS2, reused when MS2 is down. There is only one row (id 1). */
@Entity
@Table(name = "tariff_snapshot")
@Getter @NoArgsConstructor @AllArgsConstructor
public class TariffSnapshot {

    public static final Long ONLY_ID = 1L;

    @Id
    private Long id;

    private Long tariffPlanId;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal ratePerKWh;

    @Column(nullable = false)
    private Instant fetchedAt;
}
