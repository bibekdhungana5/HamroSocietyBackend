package com.hamrosociety.controller;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.request.BoundaryRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.BoundaryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/map/boundary")
@RequiredArgsConstructor
public class BoundaryController {

    private final BoundaryService boundaryService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<List<MapPoint>>> get() {

        return ResponseEntity.ok(
                ApiResponse.success("Boundary", boundaryService.get())
        );
    }

    @PutMapping
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<List<MapPoint>>> save(
            @Valid @RequestBody BoundaryRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success("Boundary saved", boundaryService.save(request))
        );
    }

    @DeleteMapping
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<Void>> remove() {

        boundaryService.remove();
        return ResponseEntity.ok(ApiResponse.success("Boundary deleted", null));
    }
}
