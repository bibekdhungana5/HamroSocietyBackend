package com.hamrosociety.repository;

import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.model.Household;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdRepository extends JpaRepository<Household, UUID> {

    List<Household> findBySocietyId(UUID societyId);

    Optional<Household> findBySocietyIdAndHouseholdNo(UUID societyId, String householdNo);

    boolean existsBySocietyIdAndHouseholdNo(UUID societyId, String householdNo);

    // Removed households count too: they keep their place and can be restored
    boolean existsByMapLocationId(UUID mapLocationId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Household x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<Household> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    Optional<Household> findByIdAndSocietyIdAndDeletedAtIsNull(UUID id, UUID societyId);

    @EntityGraph(attributePaths = "headMember")
    @Query("""
            SELECT h FROM Household h
            WHERE h.society.id = :societyId
              AND h.deletedAt IS NULL
              AND (:status IS NULL OR h.status = :status)
              AND (:search IS NULL OR LOWER(h.householdNo) LIKE :search ESCAPE '!'
                                   OR LOWER(h.houseNumber) LIKE :search ESCAPE '!')
            ORDER BY h.householdNo
            """)
    Page<Household> search(UUID societyId, String search, HouseholdStatus status, Pageable pageable);

    List<Household> findBySocietyIdAndStatusAndDeletedAtIsNull(UUID societyId, HouseholdStatus status);
}
