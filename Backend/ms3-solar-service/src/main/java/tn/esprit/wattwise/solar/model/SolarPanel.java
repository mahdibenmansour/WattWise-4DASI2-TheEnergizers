package tn.esprit.wattwise.solar.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** A group of identical panels, e.g. 8 panels of 450 W. */
@Entity
@Table(name = "solar_panels")
@Getter @Setter @NoArgsConstructor
public class SolarPanel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SolarInstallation installation;

    @Column(nullable = false, length = 60)
    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PanelType panelType;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal powerRatingW;

    @Column(nullable = false)
    private Integer quantity;

    /** 8 panels x 450 W = 3600 W = 3.6 kWp. */
    public BigDecimal capacityKWp() {
        return powerRatingW.multiply(BigDecimal.valueOf(quantity)).movePointLeft(3);
    }
}
