package com.hamrosociety.controller;

import com.hamrosociety.dto.request.LocationRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.LocationResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.LocationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/map/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<List<LocationResponse>>> list() {
        return ResponseEntity.ok(
                ApiResponse.success("Places", locationService.list())
        );
    }

    @PostMapping
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<LocationResponse>> create(
            @Valid @RequestBody LocationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Place added",
                        locationService.create(request)
                ));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<LocationResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody LocationRequest request
    ) {
        return ResponseEntity.ok(
                ApiResponse.success("Place saved", locationService.update(id, request))
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable UUID id) {
        locationService.remove(id);
        return ResponseEntity.ok(ApiResponse.success("Place deleted", null));
    }
}