package com.hamrosociety.model;

import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.enums.OwnershipType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor
@Entity
@Table(name = "households",
        uniqueConstraints = @UniqueConstraint(name = "uq_households_society_household_no", columnNames = {"society_id", "household_no"}))
public class Household {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "society_id")
    private Society society;

    @Column(name = "household_no", length = 30, nullable = false)
    private String householdNo;

    @Column(length = 30)
    private String houseNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "head_member_id")
    private SocietyMember headMember;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "map_location_id")
    private MapLocation mapLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OwnershipType ownershipType = OwnershipType.OWNER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HouseholdStatus status = HouseholdStatus.ACTIVE;

    private LocalDateTime deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
