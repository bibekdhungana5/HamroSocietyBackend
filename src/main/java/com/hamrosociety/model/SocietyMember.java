package com.hamrosociety.model;

import com.hamrosociety.enums.Gender;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor
@Entity
@Table(name = "society_members",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_society_members_society_phone", columnNames = {"society_id", "phone"}),
                @UniqueConstraint(name = "uq_society_members_society_user", columnNames = {"society_id", "user_id"})},
        indexes = {
                @Index(name = "idx_society_members_phone", columnList = "phone"),
                @Index(name = "idx_society_members_email", columnList = "email")})
public class SocietyMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "society_id")
    private Society society;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "household_id")
    private Household household;

    @Column(length = 150, nullable = false)
    private String fullName;

    @Column(length = 20, nullable = false)
    private String phone;

    @Column(length = 190)
    private String email;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private LocalDate dateOfBirth;

    @Column(length = 40)
    private String citizenshipNo;

    @Column(length = 40)
    private String relationToHead;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberRole role = MemberRole.RESIDENT;

    @Column(length = 60)
    private String committeePosition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus registrationStatus = RegistrationStatus.PRE_REGISTERED;

    private LocalDate joinedOn;

    private LocalDateTime deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
