package com.hamrosociety.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor
@Entity
@Table(name = "map_roads",
        uniqueConstraints = @UniqueConstraint(name = "uq_map_roads_from_to", columnNames = {"from_location_id", "to_location_id"}),
        indexes = @Index(name = "idx_map_roads_to", columnList = "to_location_id"))
@Check(name = "chk_map_roads_distance", constraints = "distance_m > 0")
@Check(name = "chk_map_roads_no_loop", constraints = "from_location_id <> to_location_id")
public class MapRoad {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "society_id")
    private Society society;

    @Column(length = 150)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_location_id")
    private MapLocation fromLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_location_id")
    private MapLocation toLocation;

    @Column(name = "distance_m", nullable = false, precision = 8, scale = 2)
    private BigDecimal distanceM;

    @Column(name = "is_bidirectional", nullable = false)
    private boolean isBidirectional = true;

    /** Only the bend points between the two places, as JSON [{"lat":..,"lng":..}]. Empty = straight road. */
    @Column(name = "path_points", columnDefinition = "TEXT")
    private String pathPoints;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
