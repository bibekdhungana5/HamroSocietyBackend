package com.hamrosociety.common.algorithm;

import java.util.*;

/** Dijkstra on the society map graph. Vertices = map_locations, edges = map_roads (distance_m). O((V+E) log V). */
public final class DijkstraShortestPath {

    public record Edge(UUID to, double weight) {}
    public record Result(List<UUID> path, double totalDistance) {}

    private DijkstraShortestPath() {}

    public static Optional<Result> find(Map<UUID, List<Edge>> graph, UUID source, UUID target) {
        // TODO: implement with PriorityQueue + previous-node map (see proposal section 4.3.4)
        throw new UnsupportedOperationException("TODO");
    }
}
