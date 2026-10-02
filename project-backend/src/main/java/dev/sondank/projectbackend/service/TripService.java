package dev.sondank.projectbackend.service;


import dev.sondank.projectbackend.dto.trip.TripResponse;
import dev.sondank.projectbackend.dto.trip.TripCreateRequest;
import dev.sondank.projectbackend.dto.trip.TripUpdateRequest;
import dev.sondank.projectbackend.mapper.TripMapper;
import dev.sondank.projectbackend.model.Route;
import dev.sondank.projectbackend.model.Trip;
import dev.sondank.projectbackend.model.Vehicle;
import dev.sondank.projectbackend.model.enums.TripStatus;
import dev.sondank.projectbackend.repository.RouteRepository;
import dev.sondank.projectbackend.repository.TripRepository;
import dev.sondank.projectbackend.repository.VehicleRepository;
import org.springframework.dao.DataIntegrityViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.Instant;
import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TripService {
    private static final Set<String> TRIP_SORT_FIELDS = Set.of(
            "id", "tripCode", "departureAt", "arrivalAt", "status",
            "bookingOpenAt", "bookingCloseAt", "createdAt", "updatedAt"
    );

    private final TripRepository tripRepository;

    private final RouteRepository routeRepository;

    private final VehicleRepository vehicleRepository;

    private final TripMapper tripMapper;

    @Transactional
    public TripResponse createTrip(TripCreateRequest request) {
        if (tripRepository.existsByTripCode(request.tripCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip code already exists");
        }

        Route route = routeRepository.findById(request.routeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Route not found"));
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));

        Trip trip = tripMapper.toTrip(request);
        trip.setRoute(route);
        trip.setVehicle(vehicle);
        Instant now = Instant.now();
        trip.setCreatedAt(now);
        trip.setUpdatedAt(now);

        try {
            Trip savedTrip = tripRepository.saveAndFlush(trip);
            return tripMapper.toTripResponseDTO(savedTrip);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip code already exists", exception);
            }
            throw exception;
        }
    }

    private boolean isUniqueConstraintViolation(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    @Transactional
    public TripResponse updateTrip(UUID tripId, TripUpdateRequest request) {
        if (!request.hasAnyField()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one trip field must be provided");
        }

        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));

        if (request.isTripCodeProvided()) {
            if (request.getTripCode() == null || request.getTripCode().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trip code must not be blank");
            }
            if (!request.getTripCode().equalsIgnoreCase(trip.getTripCode())
                    && tripRepository.existsByTripCode(request.getTripCode())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip code already exists");
            }
            trip.setTripCode(request.getTripCode());
        }

        if (request.isRouteIdProvided()) {
            if (request.getRouteId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Route cannot be null");
            }
            Route route = routeRepository.findById(request.getRouteId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Route not found"));
            trip.setRoute(route);
        }

        if (request.isVehicleIdProvided()) {
            if (request.getVehicleId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle cannot be null");
            }
            Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
            trip.setVehicle(vehicle);
        }

        if (request.isDepartureAtProvided()) {
            if (request.getDepartureAt() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Departure time cannot be null");
            }
            trip.setDepartureAt(request.getDepartureAt());
        }
        if (request.isArrivalAtProvided()) {
            trip.setArrivalAt(request.getArrivalAt());
        }
        if (request.isStatusProvided()) {
            if (request.getStatus() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trip status cannot be null");
            }
            trip.setStatus(request.getStatus());
        }
        if (request.isBookingOpenAtProvided()) {
            trip.setBookingOpenAt(request.getBookingOpenAt());
        }
        if (request.isBookingCloseAtProvided()) {
            trip.setBookingCloseAt(request.getBookingCloseAt());
        }

        if (trip.getArrivalAt() != null && !trip.getArrivalAt().isAfter(trip.getDepartureAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arrival time must be after departure time");
        }
        if (trip.getBookingOpenAt() != null && trip.getBookingCloseAt() != null
                && !trip.getBookingCloseAt().isAfter(trip.getBookingOpenAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Booking close time must be after booking open time");
        }

        trip.setUpdatedAt(Instant.now());

        try {
            Trip updatedTrip = tripRepository.saveAndFlush(trip);
            return tripMapper.toTripResponseDTO(updatedTrip);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip code already exists", exception);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public Page<TripResponse> getAllTrips(
            String tripCode,
            UUID routeId,
            UUID vehicleId,
            TripStatus status,
            OffsetDateTime departureFrom,
            OffsetDateTime departureTo,
            Pageable pageable
    ) {
        if (departureFrom != null && departureTo != null && !departureFrom.isBefore(departureTo)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "departure_from must be earlier than departure_to"
            );
        }

        Pageable validatedPageable = validateSort(pageable);
        String normalizedTripCode = tripCode == null || tripCode.isBlank() ? null : tripCode.trim();
        return tripRepository.searchTrips(
                normalizedTripCode,
                routeId,
                vehicleId,
                status,
                departureFrom,
                departureTo,
                validatedPageable
        );
    }

    private Pageable validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!TRIP_SORT_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid sort field '%s'. Allowed values: %s".formatted(
                                order.getProperty(), String.join(", ", TRIP_SORT_FIELDS)
                        )
                );
            }
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
    }


    @Transactional(readOnly = true)
    public TripResponse getTripById(UUID id)  {
        Trip trip = tripRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "trip not found"));

        return (tripMapper.toTripResponseDTO(trip));
    }
}
