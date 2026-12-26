package com.hamrosociety.controller;

import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.RouteResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.RouteService;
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
}
