package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.request.RoadRequest;
import com.hamrosociety.dto.response.RoadResponse;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.RoadMapper;
import com.hamrosociety.model.MapLocation;
import com.hamrosociety.model.MapRoad;
import com.hamrosociety.repository.MapLocationRepository;
import com.hamrosociety.repository.MapRoadRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.RoadService;
import com.hamrosociety.util.GeoUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoadServiceImpl implements RoadService {

    // The biggest value that fits in the distance_m column
    private static final BigDecimal MAX_DISTANCE_M = new BigDecimal("999999.99");

    private final MapRoadRepository roadRepository;
    private final MapLocationRepository locationRepository;
    private final SocietyRepository societyRepository;
    private final RoadMapper roadMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<RoadResponse> list() {

        return roadRepository.findBySocietyId(currentUser.societyId())
                .stream()
                .map(roadMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public RoadResponse create(RoadRequest request) {

        UUID societyId = currentUser.societyId();

        UUID fromId = request.fromLocationId();
        UUID toId = request.toLocationId();

        if (fromId.equals(toId)) {
            throw ApiException.badRequest("Choose two different places");
        }

        MapLocation from = findPlace(fromId, societyId);
        MapLocation to = findPlace(toId, societyId);

        if (roadRepository.existsByFromLocationIdAndToLocationId(fromId, toId)
                || roadRepository.existsByFromLocationIdAndToLocationId(toId, fromId)) {

            throw ApiException.conflict("These places are already joined");
        }

        MapRoad road = new MapRoad();

        road.setSociety(societyRepository.getReferenceById(societyId));
        road.setName(TextUtil.clean(request.name()));
        road.setFromLocation(from);
        road.setToLocation(to);

        road.setPathPoints(roadMapper.toJson(request.pathPoints()));
        road.setDistanceM(distance(road));

        road.setBidirectional(request.bidirectional());

        return roadMapper.toResponse(roadRepository.save(road));
    }

    @Override
    @Transactional
    public void remove(UUID roadId) {

        MapRoad road = roadRepository.findByIdAndSocietyId(roadId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Road"));

        roadRepository.delete(road);
    }

    @Override
    @Transactional
    public void recalculateDistances(MapLocation place) {

        roadRepository.findByLocationId(place.getId())
                .forEach(road -> road.setDistanceM(distance(road)));
    }

    /** Adds up every piece of the road: from -> each bend point -> to. */
    private BigDecimal distance(MapRoad road) {

        List<MapPoint> points = roadMapper.toLine(road);

        double metres = 0;
        for (int i = 1; i < points.size(); i++) {
            metres += GeoUtil.haversine(points.get(i - 1), points.get(i));
        }

        BigDecimal distance = BigDecimal.valueOf(metres).setScale(2, RoundingMode.HALF_UP);
        if (distance.signum() == 0) {
            throw ApiException.badRequest("The road length is 0. The two places are at the same point");
        }
        if (distance.compareTo(MAX_DISTANCE_M) > 0) {
            throw ApiException.badRequest("The road is too long. Please check the coordinates");
        }
        return distance;
    }

    private MapLocation findPlace(UUID id, UUID societyId) {

        return locationRepository.findByIdAndSocietyId(id, societyId)
                .orElseThrow(() -> ApiException.notFound("Place"));
    }
}