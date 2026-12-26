package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.response.RouteResponse;
import com.hamrosociety.enums.LocationType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.LocationMapper;
import com.hamrosociety.mapper.RoadMapper;
import com.hamrosociety.model.MapLocation;
import com.hamrosociety.model.MapRoad;
import com.hamrosociety.repository.MapLocationRepository;
import com.hamrosociety.repository.MapRoadRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.RouteService;
import com.hamrosociety.util.DijkstraShortestPath;
import com.hamrosociety.util.DijkstraShortestPath.Edge;
import com.hamrosociety.util.GeoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A place without any road (a house beside the road) is joined to the nearest point of a road.
 * That point becomes an extra stop, which splits the road into shorter pieces.
 */
@Service
@RequiredArgsConstructor
public class RouteServiceImpl implements RouteService {

    private static final int MAX_METRES_TO_ROAD = 100;

    /** A point on a road where a walk can start or end. "segment" is the index of the line point before it. */
    private record Stop(UUID id, MapPoint point, int segment, double metresFromStart) {}

    /** A road with all its points and its stops. At first the only stops are its two places. */
    private record RoadLine(MapRoad road, List<MapPoint> points, List<Stop> stops) {}

    /** Where a place joins the roads, and how far it must walk to get there. */
    private record Entry(UUID stopId, double metres) {}

    private record EntryPair(Entry start, Entry end) {
        double metres() {
            return start.metres() + end.metres();
        }
    }

    private record Step(UUID from, UUID to) {}

    /** One allowed walk between two neighbouring stops, with its points in walking order. */
    private record Walk(double metres, List<MapPoint> points) {}

    private final MapLocationRepository locationRepository;
    private final MapRoadRepository roadRepository;
    private final LocationMapper locationMapper;
    private final RoadMapper roadMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public RouteResponse find(UUID fromId, UUID toId) {

        Map<UUID, MapLocation> places = findPlaces();

        MapLocation from = findPlace(fromId, places);
        return find(from, findPlace(toId, places), places);
    }

    @Override
    @Transactional(readOnly = true)
    public RouteResponse findFromPoint(MapPoint point, UUID toId) {

        Map<UUID, MapLocation> places = findPlaces();
        return find(unsavedPlace("My location", point), findPlace(toId, places), places);
    }

    @Override
    @Transactional(readOnly = true)
    public RouteResponse findBetweenPoints(MapPoint from, MapPoint to) {

        return find(unsavedPlace("the starting point", from), unsavedPlace("the marked place", to), findPlaces());
    }

    /** It is joined to the nearest road like a house. */
    private MapLocation unsavedPlace(String name, MapPoint point) {

        MapLocation place = new MapLocation();
        place.setId(UUID.randomUUID());
        place.setName(name);
        place.setLocationType(LocationType.OTHER);
        place.setLatitude(BigDecimal.valueOf(GeoUtil.roundCoordinate(point.lat())));
        place.setLongitude(BigDecimal.valueOf(GeoUtil.roundCoordinate(point.lng())));
        return place;
    }

    private MapLocation findPlace(UUID id, Map<UUID, MapLocation> places) {

        MapLocation place = places.get(id);
        if (place == null) {
            throw ApiException.notFound("Place");
        }
        return place;
    }

    private Map<UUID, MapLocation> findPlaces() {

        return locationRepository.findBySocietyId(currentUser.societyId())
                .stream()
                .collect(Collectors.toMap(MapLocation::getId, Function.identity()));
    }

    private RouteResponse find(MapLocation from, MapLocation to, Map<UUID, MapLocation> places) {

        if (from.getId().equals(to.getId())) {
            return toResponse(List.of(from), 0, List.of(MapPoint.of(from)));
        }

        List<RoadLine> roads = roadRepository.findAllEdgesForGraph(currentUser.societyId())
                .stream()
                .map(this::toRoadLine)
                .toList();

        // This adds the extra stops, so it must be done before the graph is built
        List<EntryPair> pairs = findPairs(findEntries(from, roads), findEntries(to, roads));

        Map<Step, Walk> walks = findWalks(roads);
        Map<UUID, List<Edge>> graph = buildGraph(walks);

        // Nearest roads first. The next ones are only used when there is no route
        for (EntryPair pair : pairs) {
            Optional<DijkstraShortestPath.Result> result =
                    DijkstraShortestPath.find(graph, pair.start().stopId(), pair.end().stopId());

            if (result.isPresent()) {
                List<UUID> path = result.get().path();
                return toResponse(
                        findPlaces(from, path, to, places),
                        result.get().totalDistance() + pair.metres(),
                        buildPolyline(from, path, to, roads, walks)
                );
            }
        }
        throw new ApiException(HttpStatus.NOT_FOUND, "There is no route between these places");
    }

    private RoadLine toRoadLine(MapRoad road) {

        List<MapPoint> points = roadMapper.toLine(road);

        List<Stop> stops = new ArrayList<>();
        stops.add(new Stop(road.getFromLocation().getId(), points.getFirst(), 0, 0));
        stops.add(new Stop(road.getToLocation().getId(), points.getLast(),
                points.size() - 2, metresTo(points, points.size() - 1)));

        return new RoadLine(road, points, stops);
    }

    /** Metres along the road from its start to the point with this index. */
    private double metresTo(List<MapPoint> points, int index) {

        double metres = 0;
        for (int i = 1; i <= index; i++) {
            metres += GeoUtil.haversine(points.get(i - 1), points.get(i));
        }
        return metres;
    }

    // ---------- joining a place to the roads ----------

    /** A place on a road is its own entry. Any other place gets one entry for each road nearby. */
    private List<Entry> findEntries(MapLocation place, List<RoadLine> roads) {

        boolean connected = roads.stream().anyMatch(line ->
                line.road().getFromLocation().getId().equals(place.getId())
                        || line.road().getToLocation().getId().equals(place.getId()));
        if (connected) {
            return List.of(new Entry(place.getId(), 0));
        }

        MapPoint house = MapPoint.of(place);
        List<Entry> entries = new ArrayList<>();

        for (RoadLine line : roads) {
            Stop nearest = nearestStop(house, line);
            double metres = GeoUtil.haversine(house, nearest.point());

            if (metres <= MAX_METRES_TO_ROAD) {
                entries.add(new Entry(addStop(line, nearest), metres));
            }
        }
        if (entries.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND,
                    "There is no road within " + MAX_METRES_TO_ROAD + " m of " + place.getName());
        }
        return entries;
    }

    private Stop nearestStop(MapPoint house, RoadLine line) {

        List<MapPoint> points = line.points();
        MapPoint nearest = points.getFirst();
        int segment = 0;
        double shortest = Double.POSITIVE_INFINITY;

        for (int i = 0; i < points.size() - 1; i++) {
            MapPoint point = GeoUtil.closestPoint(house, points.get(i), points.get(i + 1));
            double metres = GeoUtil.haversine(house, point);
            if (metres < shortest) {
                shortest = metres;
                nearest = point;
                segment = i;
            }
        }

        double metresFromStart = metresTo(points, segment) + GeoUtil.haversine(points.get(segment), nearest);
        return new Stop(UUID.randomUUID(), nearest, segment, metresFromStart);
    }

    /** Uses the stop that is already at this point, for example the place at the end of the road. */
    private UUID addStop(RoadLine line, Stop stop) {

        for (Stop existing : line.stops()) {
            if (existing.point().equals(stop.point())) {
                return existing.id();
            }
        }
        line.stops().add(stop);
        return stop.id();
    }

    private List<EntryPair> findPairs(List<Entry> starts, List<Entry> ends) {

        return starts.stream()
                .flatMap(start -> ends.stream().map(end -> new EntryPair(start, end)))
                .sorted(Comparator.comparingDouble(EntryPair::metres))
                .toList();
    }

    // ---------- graph ----------

    /** Every allowed walk between neighbouring stops. A one-way road has no walks backwards. */
    private Map<Step, Walk> findWalks(List<RoadLine> roads) {

        Map<Step, Walk> walks = new HashMap<>();

        for (RoadLine line : roads) {
            List<Stop> stops = line.stops().stream()
                    .sorted(Comparator.comparingInt(Stop::segment).thenComparingDouble(Stop::metresFromStart))
                    .toList();

            for (int i = 1; i < stops.size(); i++) {
                Stop a = stops.get(i - 1);
                Stop b = stops.get(i);

                // A road without extra stops keeps its saved distance
                double metres = stops.size() == 2
                        ? line.road().getDistanceM().doubleValue()
                        : b.metresFromStart() - a.metresFromStart();

                List<MapPoint> points = new ArrayList<>();
                points.add(a.point());
                points.addAll(line.points().subList(a.segment() + 1, b.segment() + 1));
                points.add(b.point());

                walks.merge(new Step(a.id(), b.id()), new Walk(metres, points), this::shorter);
                if (line.road().isBidirectional()) {
                    walks.merge(new Step(b.id(), a.id()), new Walk(metres, points.reversed()), this::shorter);
                }
            }
        }
        return walks;
    }

    private Walk shorter(Walk a, Walk b) {
        return a.metres() <= b.metres() ? a : b;
    }

    private Map<UUID, List<Edge>> buildGraph(Map<Step, Walk> walks) {

        Map<UUID, List<Edge>> graph = new HashMap<>();
        walks.forEach((step, walk) -> graph
                .computeIfAbsent(step.from(), id -> new ArrayList<>())
                .add(new Edge(step.to(), walk.metres())));
        return graph;
    }

    // ---------- response ----------

    /** The extra stops are not places, so they are left out. */
    private List<MapLocation> findPlaces(MapLocation from, List<UUID> path, MapLocation to,
                                         Map<UUID, MapLocation> places) {

        List<MapLocation> result = new ArrayList<>();
        result.add(from);
        path.stream()
                .map(places::get)
                .filter(Objects::nonNull)
                .filter(place -> place != from && place != to)
                .forEach(result::add);
        result.add(to);
        return result;
    }

    private List<MapPoint> buildPolyline(MapLocation from, List<UUID> path, MapLocation to,
                                         List<RoadLine> roads, Map<Step, Walk> walks) {

        List<MapPoint> polyline = new ArrayList<>();
        polyline.add(MapPoint.of(from));

        // Needed when both places join at the same stop, because then there is no walk along a road
        roads.stream()
                .flatMap(line -> line.stops().stream())
                .filter(stop -> stop.id().equals(path.getFirst()))
                .findFirst()
                .ifPresent(stop -> addPoint(polyline, stop.point()));

        for (int i = 1; i < path.size(); i++) {
            walks.get(new Step(path.get(i - 1), path.get(i))).points()
                    .forEach(point -> addPoint(polyline, point));
        }

        addPoint(polyline, MapPoint.of(to));
        return polyline;
    }

    /** Skips a point that is the same as the one before it. */
    private void addPoint(List<MapPoint> polyline, MapPoint point) {

        if (!polyline.getLast().equals(point)) {
            polyline.add(point);
        }
    }

    private RouteResponse toResponse(List<MapLocation> places, double metres, List<MapPoint> polyline) {

        return new RouteResponse(
                places.stream().map(locationMapper::toResponse).toList(),
                BigDecimal.valueOf(metres).setScale(2, RoundingMode.HALF_UP),
                polyline
        );
    }
}
