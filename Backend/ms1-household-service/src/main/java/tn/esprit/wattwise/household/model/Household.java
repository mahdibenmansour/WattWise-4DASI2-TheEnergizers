package tn.esprit.wattwise.household.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Table only, as in the class diagram: meters need it. The household API is a separate part of MS1. */
@Entity
@Table(name = "households")
@Getter @Setter @NoArgsConstructor
public class Household {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String address;
    private String city;
    private Double latitude;
    private Double longitude;
    private Double surfaceArea;
    private Integer numberOfOccupants;
    private String ownerKeycloakId;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
