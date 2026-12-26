package com.hamrosociety.model;

import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.enums.SocietyType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor
@Entity
@Table(name = "societies",
        indexes = {
                @Index(name = "idx_societies_name", columnList = "name"),
                @Index(name = "idx_societies_status", columnList = "status")})
@Check(name = "chk_societies_ward_no", constraints = "ward_no BETWEEN 1 AND 33")
public class Society {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(length = 200, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SocietyType societyType;

    @Column(length = 60)
    private String registrationNo;

    @Column(length = 60, nullable = false)
    private String province;

    @Column(length = 60, nullable = false)
    private String district;

    @Column(length = 100, nullable = false)
    private String municipality;

    @Column(nullable = false)
    private Integer wardNo;

    @Column(length = 255)
    private String address;

    @Column(length = 20)
    private String contactPhone;

    @Column(length = 190)
    private String contactEmail;

    private LocalDate establishedOn;

    /** The corners of the society on the map, as JSON [{"lat":..,"lng":..}]. Null = not drawn yet. */
    @Column(columnDefinition = "TEXT")
    private String boundary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SocietyStatus status = SocietyStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by")
    private User requestedBy;

    @Column(length = 500)
    private String supportingDocUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    private LocalDateTime reviewedAt;

    /** When a rejected request was last sent again. Null = never. */
    private LocalDateTime resubmittedAt;

    /** Deleted by the developer. The data stays in the database, but nobody can open the society. */
    private LocalDateTime deletedAt;

    @Column(length = 500)
    private String reviewRemarks;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
