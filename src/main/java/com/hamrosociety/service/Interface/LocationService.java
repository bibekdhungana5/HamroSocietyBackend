package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.LocationRequest;
import com.hamrosociety.dto.response.LocationResponse;
import java.util.List;
import java.util.UUID;

public interface LocationService {

    List<LocationResponse> list();

    LocationResponse create(LocationRequest request);

    LocationResponse update(UUID locationId, LocationRequest request);

    void remove(UUID locationId);
}