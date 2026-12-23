package com.hamrosociety.repository;

import com.hamrosociety.model.MapRoad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface MapRoadRepository extends JpaRepository<MapRoad, UUID> {

    List<MapRoad> findBySocietyId(UUID societyId);

    // Loads all edges for a society to build the in-memory graph for Dijkstra
    @Query("SELECT r FROM MapRoad r WHERE r.society.id = :societyId")
    List<MapRoad> findAllEdgesForGraph(UUID societyId);
}
