package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.LocationRequest;
import com.hamrosociety.dto.response.LocationResponse;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.LocationMapper;
import com.hamrosociety.model.MapLocation;
import com.hamrosociety.repository.HouseholdRepository;
import com.hamrosociety.repository.MapLocationRepository;
import com.hamrosociety.repository.MapRoadRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.LocationService;
import com.hamrosociety.service.Interface.RoadService;
import com.hamrosociety.util.GeoUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private final MapLocationRepository locationRepository;
    private final MapRoadRepository roadRepository;
    private final HouseholdRepository householdRepository;
    private final SocietyRepository societyRepository;
    private final RoadService roadService;
    private final LocationMapper locationMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<LocationResponse> list() {
        return locationRepository.findBySocietyId(currentUser.societyId())
                .stream()
                .map(locationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {

        MapLocation location = new MapLocation();

        location.setSociety(
                societyRepository.getReferenceById(currentUser.societyId())
        );

        fill(location, request);

        return locationMapper.toResponse(
                locationRepository.save(location)
        );
    }

    @Override
    @Transactional
    public LocationResponse update(UUID locationId, LocationRequest request) {

        MapLocation location = find(locationId);
        BigDecimal oldLatitude = location.getLatitude();
        BigDecimal oldLongitude = location.getLongitude();

        fill(location, request);

        boolean moved = oldLatitude.compareTo(location.getLatitude()) != 0
                || oldLongitude.compareTo(location.getLongitude()) != 0;
        if (moved) {
            roadService.recalculateDistances(location);
        }

        return locationMapper.toResponse(location);
    }

    @Override
    @Transactional
    public void remove(UUID locationId) {

        MapLocation location = find(locationId);

        if (roadRepository.existsByLocationId(locationId)) {
            throw ApiException.conflict("This place is used by a road. Delete its roads first");
        }
        if (householdRepository.existsByMapLocationId(locationId)) {
            throw ApiException.conflict("This place is used by a household, so it cannot be deleted");
        }

        locationRepository.delete(location);
    }

    private void fill(MapLocation location, LocationRequest request) {

        location.setName(request.name().trim());
        location.setLocationType(request.locationType());
        location.setLatitude(coordinate(request.latitude()));
        location.setLongitude(coordinate(request.longitude()));
        location.setDescription(TextUtil.clean(request.description()));
    }

    /** Rounded like the database column, so distances use exactly the saved position. */
    private BigDecimal coordinate(BigDecimal degrees) {
        return BigDecimal.valueOf(GeoUtil.roundCoordinate(degrees.doubleValue()));
    }

    private MapLocation find(UUID locationId) {

        return locationRepository.findByIdAndSocietyId(locationId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Place"));
    }
}