package com.hamrosociety.repository;

import com.hamrosociety.enums.LocationType;
import com.hamrosociety.model.MapLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MapLocationRepository extends JpaRepository<MapLocation, UUID> {

    List<MapLocation> findBySocietyId(UUID societyId);

    Optional<MapLocation> findByIdAndSocietyId(UUID id, UUID societyId);

    List<MapLocation> findBySocietyIdAndLocationType(UUID societyId, LocationType locationType);
}
