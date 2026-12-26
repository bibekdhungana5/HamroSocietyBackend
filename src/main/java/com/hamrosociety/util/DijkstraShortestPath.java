package com.hamrosociety.util;

import java.util.*;

/** Dijkstra on the society map graph. Vertices = map_locations, edges = map_roads (distance_m). O((V+E) log V). */
public final class DijkstraShortestPath {

    public record Edge(UUID to, double weight) {}
    public record Result(List<UUID> path, double totalDistance) {}

    private record Node(UUID id, double distance) {}

    private DijkstraShortestPath() {}

    /** The path includes source and target. Empty when the target cannot be reached. */
    public static Optional<Result> find(Map<UUID, List<Edge>> graph, UUID source, UUID target) {
        Map<UUID, Double> distance = new HashMap<>();
        Map<UUID, UUID> previous = new HashMap<>();
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingDouble(Node::distance));

        distance.put(source, 0.0);
        queue.add(new Node(source, 0));

        while (!queue.isEmpty()) {
            Node current = queue.poll();
            if (current.id().equals(target)) {
                return Optional.of(new Result(buildPath(previous, target), current.distance()));
            }
            // An old entry: a shorter way to this place was found after it was added
            if (current.distance() > distance.get(current.id())) {
                continue;
            }
            for (Edge edge : graph.getOrDefault(current.id(), List.of())) {
                double newDistance = current.distance() + edge.weight();
                if (newDistance < distance.getOrDefault(edge.to(), Double.POSITIVE_INFINITY)) {
                    distance.put(edge.to(), newDistance);
                    previous.put(edge.to(), current.id());
                    queue.add(new Node(edge.to(), newDistance));
                }
            }
        }
        return Optional.empty();
    }

    /** Walks back from the target to the source, which has no previous place. */
    private static List<UUID> buildPath(Map<UUID, UUID> previous, UUID target) {
        LinkedList<UUID> path = new LinkedList<>();
        for (UUID place = target; place != null; place = previous.get(place)) {
            path.addFirst(place);
        }
        return path;
    }
}
