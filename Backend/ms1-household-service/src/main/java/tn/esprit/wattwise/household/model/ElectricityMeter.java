package tn.esprit.wattwise.household.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A STEG meter. It belongs to one household and is deleted with it. */
@Entity
@Table(name = "electricity_meters",
        uniqueConstraints = @UniqueConstraint(name = "uk_meter_number", columnNames = "meterNumber"),
        indexes = @Index(name = "idx_meter_household", columnList = "household_id"))
@Getter @Setter @NoArgsConstructor
public class ElectricityMeter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "household_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Household household;

    /** Number printed on the meter, unique on the whole platform. */
    @Column(nullable = false, length = 30)
    private String meterNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeterType meterType;

    /** In kVA. */
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal subscribedPower;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeterStatus status = MeterStatus.ACTIVE;

    private LocalDate installedAt;
}
