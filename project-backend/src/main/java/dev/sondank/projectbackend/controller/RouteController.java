package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.route.*;
import dev.sondank.projectbackend.service.RouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/routes")
public class RouteController {
    private final RouteService routeService;

    @GetMapping
    public ResponseEntity<List<RouteResponse>> getAllRoutes(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "isActive", required = false) Boolean isActive) {
        return ResponseEntity.ok(routeService.getAllRoutes(code, isActive));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RouteDetailResponse> getRouteById(@PathVariable UUID id) {
        return ResponseEntity.ok(routeService.getRouteById(id));
    }

    @PostMapping
    public ResponseEntity<RouteDetailResponse> createRoute(
            @RequestBody @Valid RouteCreateRequest request
    ) {
        RouteDetailResponse response = routeService.createRoute(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{routeId}/stops")
    public ResponseEntity<RouteDetailResponse> replaceStops(
            @PathVariable UUID routeId,
            @RequestBody @Valid RouteStopsReplaceRequest request
    ) {
        return ResponseEntity.ok(routeService.replaceStops(routeId, request));
    }

    @PatchMapping("/{routeId}")
    public ResponseEntity<RouteResponse> updateRoute(
            @PathVariable UUID routeId,
            @RequestBody @Valid RouteUpdateRequest request
    ) {
        return ResponseEntity.ok(routeService.updateRoute(routeId, request));
    }

    @DeleteMapping("/{routeId}")
    public ResponseEntity<Void> deleteRoute(@PathVariable UUID routeId) {
        routeService.deleteRoute(routeId);
        return ResponseEntity.noContent().build();
    }
}
