package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.station.StationCreateRequest;
import dev.sondank.projectbackend.dto.station.StationResponse;
import dev.sondank.projectbackend.dto.station.StationUpdateRequest;
import dev.sondank.projectbackend.service.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stations")
@RequiredArgsConstructor
public class StationController {
    private final StationService stationService;

    @GetMapping
    public ResponseEntity<Page<StationResponse>> getStations(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Boolean status,
            @RequestParam(required = false) String code,
            @ParameterObject @PageableDefault(size = 20, sort = "code") Pageable pageable
    ) {
        return ResponseEntity.ok(stationService.getAllStations(keyword, city, status, code, pageable));
    }

    @PostMapping
    public ResponseEntity<StationResponse> createStation(@RequestBody @Valid StationCreateRequest request) {
        StationResponse station = stationService.createStation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(station);
    }

    @GetMapping("/{id}")
    public ResponseEntity<StationResponse> getStationById(@PathVariable UUID id) {
        StationResponse station = stationService.getStationById(id);
        return ResponseEntity.ok(station);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<StationResponse> updateStationById(@PathVariable UUID id, @RequestBody @Valid StationUpdateRequest request) {
        StationResponse station = stationService.updateStationById(id, request);
        return ResponseEntity.ok(station);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStationById(@PathVariable UUID id) {
        stationService.deleteStationById(id);
        return ResponseEntity.noContent().build();
    }
}
