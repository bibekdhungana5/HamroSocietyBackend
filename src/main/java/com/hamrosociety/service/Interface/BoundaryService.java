package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.request.BoundaryRequest;

import java.util.List;

public interface BoundaryService {

    // Corners of the current society. Empty when the admin has not drawn it yet
    List<MapPoint> get();

    List<MapPoint> save(BoundaryRequest request);

    void remove();
}
