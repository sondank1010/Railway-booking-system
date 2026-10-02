package dev.sondank.projectbackend.dto.trip;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.sondank.projectbackend.model.enums.TripStatus;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * DTO for {@link dev.sondank.projectbackend.model.Trip}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TripResponse(
        UUID id,
        String tripCode,
        UUID routeId,
        UUID vehicleId,
        OffsetDateTime departureAt,
        OffsetDateTime arrivalAt,
        TripStatus status,
        Instant bookingOpenAt,
        Instant bookingCloseAt,
        Instant createdAt,
        Instant updatedAt) {

}