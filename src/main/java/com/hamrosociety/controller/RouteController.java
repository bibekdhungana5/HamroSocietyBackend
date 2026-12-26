package com.hamrosociety.controller;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.request.PointRouteRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.RouteResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.RouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/map/route")
@RequiredArgsConstructor
public class RouteController {

    private final RouteService routeService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<RouteResponse>> find(
            @RequestParam UUID from,
            @RequestParam UUID to) {

        return ResponseEntity.ok(
                ApiResponse.success("Shortest route", routeService.find(from, to))
        );
    }

    /** POST, so the position of a person is not written in the URL. */
    @PostMapping("/from-point")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<RouteResponse>> findFromPoint(
            @Valid @RequestBody MapPoint from,
            @RequestParam UUID to) {

        return ResponseEntity.ok(
                ApiResponse.success("Shortest route", routeService.findFromPoint(from, to))
        );
    }

    /** The way to a place that is only marked on the map, for example an emergency. */
    @PostMapping("/between-points")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<RouteResponse>> findBetweenPoints(
            @Valid @RequestBody PointRouteRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success("Shortest route", routeService.findBetweenPoints(request.from(), request.to()))
        );
    }
}
