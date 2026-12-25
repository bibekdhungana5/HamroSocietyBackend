package com.hamrosociety.repository;

import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.model.SocietyMember;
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
}
