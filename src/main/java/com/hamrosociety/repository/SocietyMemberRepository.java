package com.hamrosociety.repository;

import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.model.SocietyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SocietyMemberRepository extends JpaRepository<SocietyMember, UUID> {

    List<SocietyMember> findBySocietyId(UUID societyId);

    Optional<SocietyMember> findBySocietyIdAndUserId(UUID societyId, UUID userId);

    List<SocietyMember> findBySocietyIdAndRole(UUID societyId, MemberRole role);

    List<SocietyMember> findBySocietyIdAndRegistrationStatus(UUID societyId, RegistrationStatus status);

    boolean existsBySocietyIdAndPhone(UUID societyId, String phone);
}
