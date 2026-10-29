package dev.sondank.projectbackend.service;


import org.springframework.security.access.prepost.PreAuthorize;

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

    private final TripInitializationService tripInitializationService;
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public TripResponse createTrip(TripCreateRequest request) {
        if (tripRepository.existsByTripCode(request.tripCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip code already exists");
        }

        if (request.status() != TripStatus.SCHEDULED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New trips must have SCHEDULED status"
            );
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

        Trip savedTrip;

        try {
            savedTrip = tripRepository.saveAndFlush(trip);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Trip code already exists",
                        exception
                );
            }

            throw exception;
        }

        tripInitializationService.initialize(savedTrip, request);
        tripRepository.flush();
        return tripMapper.toTripResponseDTO(savedTrip);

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
    @PreAuthorize("hasRole('ADMIN')")
    public TripResponse updateTrip(UUID tripId, TripUpdateRequest request) {
        if (!request.hasAnyField()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one trip field must be provided"
            );
        }

        Trip trip = tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Trip not found"
                ));

        // Các field này liên quan đến stops/seats đã khởi tạo.
        // Không sửa riêng lẻ qua endpoint PATCH thông thường.
        if (request.isRouteIdProvided()
                || request.isVehicleIdProvided()
                || request.isDepartureAtProvided()
                || request.isArrivalAtProvided()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Route, vehicle and timetable cannot be changed through this endpoint"
            );
        }

        if (request.isTripCodeProvided()) {
            String tripCode = request.getTripCode();

            if (tripCode == null || tripCode.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trip code must not be blank"
                );
            }

            if (!tripCode.equals(trip.getTripCode())
                    && tripRepository.existsByTripCode(tripCode)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Trip code already exists"
                );
            }

            trip.setTripCode(tripCode);
        }

        if (request.isStatusProvided()) {
            if (request.getStatus() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trip status cannot be null"
                );
            }

            requireValidStatusTransition(trip.getStatus(), request.getStatus());
            trip.setStatus(request.getStatus());
        }

        if (request.isBookingOpenAtProvided()) {
            trip.setBookingOpenAt(request.getBookingOpenAt());
        }

        if (request.isBookingCloseAtProvided()) {
            trip.setBookingCloseAt(request.getBookingCloseAt());
        }

        if (trip.getBookingOpenAt() != null
                && trip.getBookingCloseAt() != null
                && !trip.getBookingCloseAt().isAfter(trip.getBookingOpenAt())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking close time must be after booking open time"
            );
        }

        trip.setUpdatedAt(Instant.now());

        try {
            Trip updatedTrip = tripRepository.saveAndFlush(trip);
            return tripMapper.toTripResponseDTO(updatedTrip);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Trip code already exists",
                        exception
                );
            }

            throw exception;
        }
    }

    private void requireValidStatusTransition(TripStatus current, TripStatus target) {
        if (current == target) {
            return;
        }
        if (target == TripStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Trip cancellation requires booking and payment handling and is not supported through PATCH");
        }
        boolean allowed = switch (current) {
            case SCHEDULED -> target == TripStatus.BOARDING;
            case BOARDING -> target == TripStatus.DEPARTED;
            case DEPARTED -> target == TripStatus.ARRIVED;
            case ARRIVED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change trip status from " + current + " to " + target);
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
