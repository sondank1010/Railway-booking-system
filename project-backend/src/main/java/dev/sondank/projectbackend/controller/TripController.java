package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.trip.TripResponse;
import dev.sondank.projectbackend.dto.trip.TripCreateRequest;
import dev.sondank.projectbackend.dto.trip.TripUpdateRequest;
import dev.sondank.projectbackend.model.enums.TripStatus;
import dev.sondank.projectbackend.service.TripService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trips")
@RequiredArgsConstructor
public class TripController {
    private final TripService tripService;
    private final dev.sondank.projectbackend.service.TripSeatViewService tripSeatViewService;

    @GetMapping("/{tripId}/seats")
    public ResponseEntity<dev.sondank.projectbackend.dto.trip.TripSeatLayoutResponse> getTripSeats(@PathVariable UUID tripId) {
        return ResponseEntity.ok(tripSeatViewService.getLayout(tripId));
    }


    @PostMapping
    public ResponseEntity<TripResponse> createTrip(@Valid @RequestBody TripCreateRequest request) {
        TripResponse trip = tripService.createTrip(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(trip);
    }

    @PatchMapping("/{tripId}")
    public ResponseEntity<TripResponse> updateTrip(
            @PathVariable UUID tripId,
            @Valid @RequestBody TripUpdateRequest request
    ) {
        return ResponseEntity.ok(tripService.updateTrip(tripId, request));
    }

    @GetMapping
    public ResponseEntity<Page<TripResponse>> getAllTrips(
            @RequestParam(name = "trip_code", required = false) String tripCode,
            @RequestParam(name = "route_id", required = false) UUID routeId,
            @RequestParam(name = "vehicle_id", required = false) UUID vehicleId,
            @RequestParam(required = false) TripStatus status,
            @RequestParam(name = "departure_from", required = false) OffsetDateTime departureFrom,
            @RequestParam(name = "departure_to", required = false) OffsetDateTime departureTo,
            @ParameterObject @PageableDefault(size = 20, sort = "departureAt") Pageable pageable
    ) {
        return ResponseEntity.ok(tripService.getAllTrips(
                tripCode, routeId, vehicleId, status, departureFrom, departureTo, pageable
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TripResponse> getTripById(@PathVariable UUID id) {
       TripResponse trip = tripService.getTripById(id);
       return ResponseEntity.ok(trip);
    }


}
