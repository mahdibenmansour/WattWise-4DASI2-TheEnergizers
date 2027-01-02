package tn.esprit.wattwise.solar.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What one installation produced on one day. The database refuses two records for the same day. */
@Entity
@Table(name = "production_records",
        uniqueConstraints = @UniqueConstraint(name = "uk_record_day", columnNames = {"installation_id", "recordDate"}))
@Getter @Setter @NoArgsConstructor
public class ProductionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SolarInstallation installation;

    @Column(nullable = false)
    private LocalDate recordDate;

    /** BigDecimal and not double: these numbers become money, so they must be exact. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal producedKWh;

    /** Part used directly in the house. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal selfConsumedKWh;

    /** Part sent to the STEG grid. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal exportedKWh;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecordSource source = RecordSource.MANUAL;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
