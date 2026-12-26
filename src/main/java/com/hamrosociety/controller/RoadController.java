package com.hamrosociety.controller;

import com.hamrosociety.dto.request.RoadRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.RoadResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.RoadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/map/roads")
@RequiredArgsConstructor
public class RoadController {

    private final RoadService roadService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<List<RoadResponse>>> list() {

        return ResponseEntity.ok(
                ApiResponse.success("Roads", roadService.list())
        );
    }

    @PostMapping
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<RoadResponse>> create(
            @Valid @RequestBody RoadRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Road added",
                        roadService.create(request)
                ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable UUID id) {

        roadService.remove(id);
        return ResponseEntity.ok(ApiResponse.success("Road deleted", null));
    }
}