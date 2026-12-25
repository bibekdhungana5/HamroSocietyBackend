package com.hamrosociety.repository;

import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.model.SocietyMember;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SocietyMemberRepository extends JpaRepository<SocietyMember, UUID> {

    List<SocietyMember> findBySocietyId(UUID societyId);

    Optional<SocietyMember> findBySocietyIdAndUserId(UUID societyId, UUID userId);

    List<SocietyMember> findBySocietyIdAndRole(UUID societyId, MemberRole role);

    List<SocietyMember> findBySocietyIdAndRegistrationStatus(UUID societyId, RegistrationStatus status);

    boolean existsBySocietyIdAndPhone(UUID societyId, String phone);

    // "Usable" = member not deleted, INACTIVE or LEFT, and the society is ACTIVE
    @Query("""
            SELECT m FROM SocietyMember m JOIN FETCH m.society s
            WHERE m.user.id = :userId
              AND m.deletedAt IS NULL
              AND m.registrationStatus IN (com.hamrosociety.enums.RegistrationStatus.PRE_REGISTERED,
                                           com.hamrosociety.enums.RegistrationStatus.ACTIVE)
              AND s.status = com.hamrosociety.enums.SocietyStatus.ACTIVE
            ORDER BY s.name
            """)
    List<SocietyMember> findUsableByUserId(UUID userId);

    @Query("""
            SELECT m FROM SocietyMember m JOIN FETCH m.society s
            WHERE m.phone = :phone
              AND m.deletedAt IS NULL
              AND m.registrationStatus IN (com.hamrosociety.enums.RegistrationStatus.PRE_REGISTERED,
                                           com.hamrosociety.enums.RegistrationStatus.ACTIVE)
              AND s.status = com.hamrosociety.enums.SocietyStatus.ACTIVE
            ORDER BY s.name
            """)
    List<SocietyMember> findUsableByPhone(String phone);

    @Query("""
            SELECT m FROM SocietyMember m JOIN FETCH m.society s
            WHERE m.email = :email
              AND m.deletedAt IS NULL
              AND m.registrationStatus IN (com.hamrosociety.enums.RegistrationStatus.PRE_REGISTERED,
                                           com.hamrosociety.enums.RegistrationStatus.ACTIVE)
              AND s.status = com.hamrosociety.enums.SocietyStatus.ACTIVE
            ORDER BY s.name
            """)
    List<SocietyMember> findUsableByEmail(String email);

    // ACTIVE = has logged in at least once and is not removed
    @Query("""
            SELECT m FROM SocietyMember m
            WHERE m.society.id = :societyId
              AND m.deletedAt IS NULL
              AND m.registrationStatus = com.hamrosociety.enums.RegistrationStatus.ACTIVE
            """)
    List<SocietyMember> findActiveBySocietyId(UUID societyId);

    @Query("""
            SELECT m FROM SocietyMember m
            WHERE m.household.id = :householdId
              AND m.deletedAt IS NULL
              AND m.registrationStatus = com.hamrosociety.enums.RegistrationStatus.ACTIVE
            """)
    List<SocietyMember> findActiveByHouseholdId(UUID householdId);

    Optional<SocietyMember> findByIdAndSocietyIdAndDeletedAtIsNull(UUID id, UUID societyId);

    Optional<SocietyMember> findBySocietyIdAndPhone(UUID societyId, String phone);

    List<SocietyMember> findBySocietyIdAndEmailAndDeletedAtIsNull(UUID societyId, String email);

    boolean existsByHouseholdIdAndDeletedAtIsNull(UUID householdId);

    @Query("""
            SELECT COUNT(m) FROM SocietyMember m
            WHERE m.society.id = :societyId
              AND m.role = com.hamrosociety.enums.MemberRole.ADMIN
              AND m.deletedAt IS NULL
              AND m.registrationStatus = com.hamrosociety.enums.RegistrationStatus.ACTIVE
            """)
    long countActiveAdmins(UUID societyId);

    @EntityGraph(attributePaths = "household")
    @Query("""
            SELECT m FROM SocietyMember m
            WHERE m.society.id = :societyId
              AND m.deletedAt IS NULL
              AND (:role IS NULL OR m.role = :role)
              AND (:householdId IS NULL OR m.household.id = :householdId)
              AND (:search IS NULL OR LOWER(m.fullName) LIKE :search ESCAPE '!'
                                   OR m.phone LIKE :search ESCAPE '!'
                                   OR m.email LIKE :search ESCAPE '!')
            ORDER BY m.fullName, m.id
            """)
    Page<SocietyMember> search(UUID societyId, String search, MemberRole role, UUID householdId, Pageable pageable);

    // Name only, so residents cannot find out whose phone or email something is
    @EntityGraph(attributePaths = "household")
    @Query("""
            SELECT m FROM SocietyMember m
            WHERE m.society.id = :societyId
              AND m.deletedAt IS NULL
              AND (:search IS NULL OR LOWER(m.fullName) LIKE :search ESCAPE '!')
            ORDER BY m.fullName, m.id
            """)
    Page<SocietyMember> searchByName(UUID societyId, String search, Pageable pageable);

    @Query("SELECT m.household.id FROM SocietyMember m WHERE m.id = :memberId AND m.household IS NOT NULL")
    Optional<UUID> findHouseholdIdByMemberId(UUID memberId);

    @Query("""
            SELECT COUNT(m) FROM SocietyMember m
            WHERE m.society.id = :societyId
              AND m.deletedAt IS NULL
              AND m.registrationStatus = com.hamrosociety.enums.RegistrationStatus.ACTIVE
            """)
    long countActiveBySocietyId(UUID societyId);
}
