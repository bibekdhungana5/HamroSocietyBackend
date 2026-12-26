package com.hamrosociety.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.hamrosociety.ApiTestBase;
import com.hamrosociety.model.Household;
import com.hamrosociety.repository.MapLocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MapTest extends ApiTestBase {

    private static final String LOCATIONS = "/api/map/locations";
    private static final String ROADS = "/api/map/roads";
    private static final String BOUNDARY = "/api/map/boundary";

    @Autowired private MapLocationRepository locations;

    private TestSociety a;
    private TestSociety b;
    private String gate;
    private String temple;
    private String school;

    /** Gate, temple and school are on one line, 0.001 degrees (about 111 m) apart. */
    @BeforeEach
    void setUp() throws Exception {
        a = newSociety("A");
        b = newSociety("B");
        gate = place(a, "Gate", 27.700, 85.300);
        temple = place(a, "Temple", 27.701, 85.300);
        school = place(a, "School", 27.702, 85.300);
    }

    // ---------- roads ----------

    @Test
    void curvedRoadIsLongerThanStraight() throws Exception {
        Result straight = road(gate, temple, true);
        assertThat(straight.status()).isEqualTo(201);
        assertThat(straight.data().get("pathPoints")).isEmpty();
        assertThat(distance(straight)).isCloseTo(111.19, within(0.01));
        assertThat(delete(a.adminToken(), ROADS + "/" + straight.id()).status()).isEqualTo(200);

        Result curved = road(gate, temple, true, point(27.7002, 85.301), point(27.7008, 85.301));
        assertThat(distance(curved)).isGreaterThan(distance(straight));
        JsonNode saved = get(a.residentToken(), ROADS).data().get(0);
        assertThat(coordinates(saved.get("pathPoints"))).containsExactly("27.7002,85.301", "27.7008,85.301");
        assertThat(saved.get("distanceM").asDouble()).isEqualTo(distance(curved));
    }

    @Test
    void wrongRoadsAreRejected() throws Exception {
        assertThat(road(gate, temple, true, point(91, 85.3)).status()).isEqualTo(400);
        assertThat(road(gate, temple, true, point(27.7, 181)).status()).isEqualTo(400);
        assertThat(road(gate, temple, true, Map.of("lat", 27.7)).status()).isEqualTo(400);
        assertThat(road(gate, temple, true, (Map<String, Object>) null).status()).isEqualTo(400);

        List<Map<String, Object>> tooMany = Collections.nCopies(201, point(27.7005, 85.3));
        assertThat(sendRoad(gate, temple, true, tooMany).body().get("message").asText()).isEqualTo("A road can have at most 200 bend points");
        assertThat(sendRoad(gate, temple, true, tooMany.subList(0, 200)).status()).isEqualTo(201);

        String samePoint = place(a, "Same point", 27.700, 85.300);
        assertThat(road(gate, samePoint, true).status()).isEqualTo(400);
        String farAway = place(a, "Far away", -27.7, -85.3);
        assertThat(road(gate, farAway, true).status()).isEqualTo(400);
    }

    @Test
    void onlyTheAdminOfTheSocietyDeletesARoad() throws Exception {
        String url = ROADS + "/" + road(gate, temple, true).id();
        assertThat(delete(a.residentToken(), url).status()).isEqualTo(403);
        assertThat(delete(a.committeeToken(), url).status()).isEqualTo(403);
        assertThat(delete(b.adminToken(), url).status()).isEqualTo(404);
        assertThat(delete(a.adminToken(), url).status()).isEqualTo(200);
        assertThat(get(a.adminToken(), ROADS).data()).isEmpty();
    }

    // ---------- places ----------

    @Test
    void movingAPlaceRecalculatesItsRoads() throws Exception {
        road(gate, temple, true);
        road(temple, school, true);

        assertThat(put(a.adminToken(), LOCATIONS + "/" + gate, location("Main gate", 27.699, 85.300)).status()).isEqualTo(200);

        for (JsonNode road : get(a.adminToken(), ROADS).data()) {
            double expected = road.get("fromLocationId").asText().equals(gate) ? 222.39 : 111.19;
            assertThat(road.get("distanceM").asDouble()).isCloseTo(expected, within(0.01));
        }

        // Moving it onto the next place would make a road of 0 metres, so nothing is saved
        assertThat(put(a.adminToken(), LOCATIONS + "/" + gate, location("Gate", 27.701, 85.300)).status()).isEqualTo(400);
        assertThat(locations.findById(UUID.fromString(gate)).orElseThrow().getLatitude()).isEqualByComparingTo("27.699");
    }

    @Test
    void usedPlaceCannotBeDeleted() throws Exception {
        String roadId = road(gate, temple, true).id();
        for (String used : List.of(gate, temple)) {
            Result result = delete(a.adminToken(), LOCATIONS + "/" + used);
            assertThat(result.status()).isEqualTo(409);
            assertThat(result.body().get("message").asText()).contains("used by a road");
        }

        Household household = newHousehold(a.society(), "H-1");
        household.setMapLocation(locations.findById(UUID.fromString(school)).orElseThrow());
        households.save(household);
        Result result = delete(a.adminToken(), LOCATIONS + "/" + school);
        assertThat(result.status()).isEqualTo(409);
        assertThat(result.body().get("message").asText()).contains("used by a household");

        delete(a.adminToken(), ROADS + "/" + roadId);
        assertThat(delete(a.adminToken(), LOCATIONS + "/" + gate).status()).isEqualTo(200);
        assertThat(get(a.adminToken(), LOCATIONS).data()).hasSize(2);
    }

    @Test
    void onlyTheAdminOfTheSocietyChangesAPlace() throws Exception {
        String url = LOCATIONS + "/" + gate;
        Map<String, Object> request = location("New name", 27.7, 85.3);
        assertThat(put(a.residentToken(), url, request).status()).isEqualTo(403);
        assertThat(delete(a.residentToken(), url).status()).isEqualTo(403);
        assertThat(put(b.adminToken(), url, request).status()).isEqualTo(404);
        assertThat(delete(b.adminToken(), url).status()).isEqualTo(404);
    }

    // ---------- shortest route ----------

    @Test
    void shortestOfTwoWaysWins() throws Exception {
        // The direct road has fewer stops but makes a big detour
        road(gate, school, true, point(27.701, 85.310));
        road(gate, temple, true);
        road(temple, school, true);

        Result route = route(gate, school);
        assertThat(route.status()).isEqualTo(200);
        assertThat(placeIds(route)).containsExactly(gate, temple, school);
        assertThat(route.data().get("totalDistanceM").asDouble()).isCloseTo(222.39, within(0.02));
        assertThat(polyline(route)).containsExactly("27.7,85.3", "27.701,85.3", "27.702,85.3");
    }

    @Test
    void oneWayRoadWorksInOneDirection() throws Exception {
        road(gate, temple, false);
        assertThat(route(gate, temple).status()).isEqualTo(200);
        assertThat(route(temple, gate).status()).isEqualTo(404);
    }

    @Test
    void noRouteGivesAClearMessage() throws Exception {
        road(gate, temple, true);
        road(school, place(a, "Far", 27.710, 85.300), true);
        Result route = route(gate, school);
        assertThat(route.status()).isEqualTo(404);
        assertThat(route.body().get("message").asText()).isEqualTo("There is no route between these places");
    }

    @Test
    void polylineIsReversedWhenWalkedBackwards() throws Exception {
        road(gate, temple, true, point(27.7002, 85.301), point(27.7008, 85.302));
        // The last bend point is the school itself: it must not appear twice
        road(temple, school, true, point(27.7015, 85.301), point(27.702, 85.300));

        List<String> forward = polyline(route(gate, school));
        assertThat(forward).containsExactly("27.7,85.3", "27.7002,85.301", "27.7008,85.302",
                "27.701,85.3", "27.7015,85.301", "27.702,85.3");

        Result back = route(school, gate);
        assertThat(placeIds(back)).containsExactly(school, temple, gate);
        assertThat(polyline(back)).containsExactlyElementsOf(forward.reversed());
    }

    @Test
    void samePlaceIsARouteOfZero() throws Exception {
        Result route = route(gate, gate);
        assertThat(route.status()).isEqualTo(200);
        assertThat(placeIds(route)).containsExactly(gate);
        assertThat(route.data().get("totalDistanceM").asDouble()).isZero();
        assertThat(polyline(route)).containsExactly("27.7,85.3");
    }

    @Test
    void anotherSocietysPlaceIsNotFound() throws Exception {
        String other = place(b, "Other", 27.703, 85.300);
        assertThat(route(gate, other).status()).isEqualTo(404);
        assertThat(route(other, gate).body().get("message").asText()).isEqualTo("Place not found");
        assertThat(route(other, other).status()).isEqualTo(404);
        assertThat(road(gate, other, true).status()).isEqualTo(404);
    }

    // ---------- places without a road ----------

    @Test
    void unconnectedHouseJoinsTheNearestPointOfARoad() throws Exception {
        road(gate, temple, true);
        String house = place(a, "House", 27.7004, 85.3005);

        // 49.23 m from the house to the road, then 66.72 m along the road
        Result route = route(house, temple);
        assertThat(placeIds(route)).containsExactly(house, temple);
        assertThat(polyline(route)).containsExactly("27.7004,85.3005", "27.7004,85.3", "27.701,85.3");
        assertThat(total(route)).isCloseTo(115.94, within(0.05));

        Result back = route(temple, house);
        assertThat(placeIds(back)).containsExactly(temple, house);
        assertThat(polyline(back)).containsExactlyElementsOf(polyline(route).reversed());
        assertThat(total(back)).isEqualTo(total(route));
        assertThat(total(route(house, house))).isZero();
    }

    @Test
    void houseBeyondTheEndOfARoadJoinsAtTheEnd() throws Exception {
        road(gate, temple, true);
        String house = place(a, "House", 27.6995, 85.300);

        Result route = route(house, temple);
        assertThat(placeIds(route)).containsExactly(house, gate, temple);
        assertThat(polyline(route)).containsExactly("27.6995,85.3", "27.7,85.3", "27.701,85.3");
        assertThat(total(route)).isCloseTo(166.79, within(0.02));
    }

    @Test
    void houseWithoutARoadNearbyGetsAClearMessage() throws Exception {
        road(gate, temple, true);
        // The school is 111 m from the temple
        for (Result route : List.of(route(school, gate), route(gate, school))) {
            assertThat(route.status()).isEqualTo(404);
            assertThat(route.body().get("message").asText()).isEqualTo("There is no road within 100 m of School");
        }
    }

    @Test
    void twoHousesOnTheSameRoadWalkDirectlyBetweenThem() throws Exception {
        road(gate, temple, true, point(27.7005, 85.3002));
        String first = place(a, "First", 27.700, 85.2995);
        String second = place(a, "Second", 27.701, 85.2995);

        Result atTheEnds = route(first, second);
        assertThat(placeIds(atTheEnds)).containsExactly(first, gate, temple, second);

        String low = place(a, "Low", 27.7002, 85.3003);
        String high = place(a, "High", 27.7008, 85.3003);
        Result route = route(low, high);
        assertThat(placeIds(route)).containsExactly(low, high);
        List<String> line = polyline(route);
        assertThat(line).hasSize(5);
        assertThat(line.get(2)).isEqualTo("27.7005,85.3002");
        assertThat(polyline(route(high, low))).containsExactlyElementsOf(line.reversed());
    }

    @Test
    void twoHousesOnAOneWayRoadFollowItsDirection() throws Exception {
        road(gate, temple, false);
        String low = place(a, "Low", 27.7003, 85.3002);
        String high = place(a, "High", 27.7007, 85.3002);
        String opposite = place(a, "Opposite", 27.7003, 85.2998);

        // 19.69 m to the road + 44.48 m along it + 19.69 m to the other house
        assertThat(total(route(low, high))).isCloseTo(83.86, within(0.05));
        assertThat(route(high, low).status()).isEqualTo(404);
        // Both join at the same point, so the direction does not matter
        assertThat(total(route(low, opposite))).isCloseTo(39.38, within(0.05));
        assertThat(total(route(opposite, low))).isCloseTo(39.38, within(0.05));
    }

    @Test
    void nextNearestRoadIsUsedWhenTheNearestIsOneWayInTheWrongDirection() throws Exception {
        road(gate, temple, false);
        String east = place(a, "East", 27.701, 85.3007);
        road(gate, east, true, point(27.700, 85.3007));
        String house = place(a, "House", 27.7005, 85.3002);

        assertThat(polyline(route(house, temple)).get(1)).isEqualTo("27.7005,85.3");
        assertThat(polyline(route(house, gate))).containsExactly(
                "27.7005,85.3002", "27.7005,85.3007", "27.7,85.3007", "27.7,85.3");
    }

    @Test
    void nextNearestRoadIsAlsoTriedForTheDestination() throws Exception {
        // The nearest road can only be entered at the temple, which nobody can reach
        road(temple, gate, false);
        String east = place(a, "East", 27.701, 85.3007);
        road(gate, east, true, point(27.700, 85.3007));
        String house = place(a, "House", 27.7005, 85.3002);

        assertThat(polyline(route(gate, house))).containsExactly(
                "27.7,85.3", "27.7,85.3007", "27.7005,85.3007", "27.7005,85.3002");
    }

    // ---------- my location ----------

    @Test
    void routeFromAPointJoinsTheNearestRoad() throws Exception {
        road(gate, temple, true);

        Result route = routeFrom(27.7004, 85.3005, temple);
        assertThat(route.status()).isEqualTo(200);
        assertThat(polyline(route)).containsExactly("27.7004,85.3005", "27.7004,85.3", "27.701,85.3");
        assertThat(total(route)).isCloseTo(115.94, within(0.05));
        assertThat(route.data().get("places").get(0).get("name").asText()).isEqualTo("My location");
        // The point is not saved as a place
        assertThat(get(a.residentToken(), LOCATIONS).data()).hasSize(3);
    }

    @Test
    void wrongPointsAreRejected() throws Exception {
        road(gate, temple, true);
        assertThat(routeFrom(91, 85.3, temple).status()).isEqualTo(400);
        assertThat(routeFrom(27.7, 85.3, place(b, "Other", 27.7, 85.3)).status()).isEqualTo(404);
        Result far = routeFrom(27.72, 85.3, temple);
        assertThat(far.status()).isEqualTo(404);
        assertThat(far.body().get("message").asText()).isEqualTo("There is no road within 100 m of My location");
    }

    @Test
    void routeToAMarkedPointFollowsTheRoads() throws Exception {
        road(gate, temple, true);

        // Both points are beside the road, one on each side
        Result route = routeBetween(point(27.7002, 85.3005), point(27.7008, 85.2995));
        assertThat(route.status()).isEqualTo(200);
        assertThat(polyline(route))
                .containsExactly("27.7002,85.3005", "27.7002,85.3", "27.7008,85.3", "27.7008,85.2995");
        assertThat(get(a.residentToken(), LOCATIONS).data()).hasSize(3);
    }

    @Test
    void routeToAMarkedPointTakesTheShortestRoads() throws Exception {
        String corner = place(a, "Corner", 27.7, 85.305);
        road(gate, temple, true);
        road(gate, corner, true);
        road(corner, temple, true);

        // From the gate to the temple the direct road is shorter than the one over the corner
        assertThat(polyline(routeBetween(point(27.7, 85.3), point(27.701, 85.3))))
                .containsExactly("27.7,85.3", "27.701,85.3");
    }

    @Test
    void wrongMarkedPointsAreRejected() throws Exception {
        road(gate, temple, true);
        assertThat(routeBetween(point(27.7, 85.3), point(91, 85.3)).status()).isEqualTo(400);
        assertThat(post(a.residentToken(), BETWEEN, Map.of("from", point(27.7, 85.3))).status()).isEqualTo(400);

        Result far = routeBetween(point(27.7, 85.3), point(27.72, 85.3));
        assertThat(far.status()).isEqualTo(404);
        assertThat(far.body().get("message").asText())
                .isEqualTo("There is no road within 100 m of the marked place");
        // Another society has its own roads
        assertThat(post(b.residentToken(), BETWEEN,
                Map.of("from", point(27.7, 85.3), "to", point(27.701, 85.3))).status()).isEqualTo(404);
    }

    // ---------- boundary ----------

    @Test
    void adminDrawsTheBoundaryAndMembersSeeIt() throws Exception {
        assertThat(get(a.residentToken(), BOUNDARY).data()).isEmpty();

        List<Map<String, Object>> corners = List.of(point(27.69, 85.29), point(27.71, 85.29), point(27.71, 85.31));
        assertThat(put(a.adminToken(), BOUNDARY, Map.of("points", corners)).status()).isEqualTo(200);
        assertThat(coordinates(get(a.residentToken(), BOUNDARY).data()))
                .containsExactly("27.69,85.29", "27.71,85.29", "27.71,85.31");
        assertThat(get(b.residentToken(), BOUNDARY).data()).isEmpty();

        assertThat(delete(a.adminToken(), BOUNDARY).status()).isEqualTo(200);
        assertThat(get(a.residentToken(), BOUNDARY).data()).isEmpty();
    }

    @Test
    void wrongBoundariesAreRejected() throws Exception {
        List<Map<String, Object>> two = List.of(point(27.69, 85.29), point(27.71, 85.29));
        assertThat(put(a.adminToken(), BOUNDARY, Map.of("points", two)).status()).isEqualTo(400);
        assertThat(put(a.adminToken(), BOUNDARY, Map.of()).status()).isEqualTo(400);
        List<Map<String, Object>> wrong = List.of(point(27.69, 85.29), point(27.71, 85.29), point(95, 85.31));
        assertThat(put(a.adminToken(), BOUNDARY, Map.of("points", wrong)).status()).isEqualTo(400);

        List<Map<String, Object>> good = List.of(point(27.69, 85.29), point(27.71, 85.29), point(27.71, 85.31));
        assertThat(put(a.residentToken(), BOUNDARY, Map.of("points", good)).status()).isEqualTo(403);
        assertThat(put(a.committeeToken(), BOUNDARY, Map.of("points", good)).status()).isEqualTo(403);
        assertThat(delete(a.residentToken(), BOUNDARY).status()).isEqualTo(403);
    }

    // ---------- helpers ----------

    private static final String BETWEEN = "/api/map/route/between-points";

    private Result routeBetween(Map<String, Object> from, Map<String, Object> to) throws Exception {
        return post(a.residentToken(), BETWEEN, Map.of("from", from, "to", to));
    }

    private Result routeFrom(double lat, double lng, String to) throws Exception {
        return post(a.residentToken(), "/api/map/route/from-point?to=" + to, point(lat, lng));
    }

    private String place(TestSociety society, String name, double lat, double lng) throws Exception {
        return post(society.adminToken(), LOCATIONS, location(name, lat, lng)).id();
    }

    private Map<String, Object> location(String name, double lat, double lng) {
        return Map.of("name", name, "locationType", "OTHER", "latitude", lat, "longitude", lng);
    }

    private Map<String, Object> point(double lat, double lng) {
        return Map.of("lat", lat, "lng", lng);
    }

    @SafeVarargs
    private Result road(String from, String to, boolean bidirectional, Map<String, Object>... bends) throws Exception {
        return sendRoad(from, to, bidirectional, Arrays.asList(bends));
    }

    private Result sendRoad(String from, String to, boolean bidirectional, List<Map<String, Object>> bends) throws Exception {
        return post(a.adminToken(), ROADS, Map.of("fromLocationId", from, "toLocationId", to,
                "bidirectional", bidirectional, "pathPoints", bends));
    }

    /** Asked by a resident, because every member can use it. */
    private Result route(String from, String to) throws Exception {
        return get(a.residentToken(), "/api/map/route?from=" + from + "&to=" + to);
    }

    private double distance(Result road) {
        return road.data().get("distanceM").asDouble();
    }

    private double total(Result route) {
        return route.data().get("totalDistanceM").asDouble();
    }

    private List<String> placeIds(Result route) {
        return route.data().get("places").findValuesAsText("id");
    }

    private List<String> polyline(Result route) {
        return coordinates(route.data().get("polyline"));
    }

    private List<String> coordinates(JsonNode points) {
        List<String> result = new ArrayList<>();
        points.forEach(p -> result.add(p.get("lat").asDouble() + "," + p.get("lng").asDouble()));
        return result;
    }
}
