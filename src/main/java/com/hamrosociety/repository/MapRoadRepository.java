package com.hamrosociety.repository;

import com.hamrosociety.model.MapRoad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MapRoadRepository extends JpaRepository<MapRoad, UUID> {

    List<MapRoad> findBySocietyId(UUID societyId);

    // Loads all edges for a society to build the in-memory graph for Dijkstra
    @Query("SELECT r FROM MapRoad r WHERE r.society.id = :societyId")
    List<MapRoad> findAllEdgesForGraph(UUID societyId);

    boolean existsByFromLocationIdAndToLocationId(UUID fromId, UUID toId);

    Optional<MapRoad> findByIdAndSocietyId(UUID id, UUID societyId);

    @Query("""
            SELECT r FROM MapRoad r
            JOIN FETCH r.fromLocation
            JOIN FETCH r.toLocation
            WHERE r.fromLocation.id = :locationId OR r.toLocation.id = :locationId
            """)
    List<MapRoad> findByLocationId(UUID locationId);

    @Query("SELECT COUNT(r) > 0 FROM MapRoad r WHERE r.fromLocation.id = :locationId OR r.toLocation.id = :locationId")
    boolean existsByLocationId(UUID locationId);
}
