package dev.sondank.projectbackend.dto.trip;

import dev.sondank.projectbackend.model.enums.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Request body for creating a trip")
public record TripCreateRequest(
        @Schema(description = "Unique trip code", example = "SE1-20261001")
        @NotBlank(message = "Trip code must not be blank")
        @Size(max = 40, message = "Trip code must not exceed 40 characters")
        String tripCode,

        @Schema(description = "Route identifier", example = "8d7f1f46-8041-4a50-9639-aebf79ccf871")
        @NotNull(message = "Route is required")
        UUID routeId,

        @Schema(description = "Vehicle identifier", example = "a723241e-59c2-4f8f-b46a-1804293fba22")
        @NotNull(message = "Vehicle is required")
        UUID vehicleId,

        @Schema(description = "Scheduled departure time", example = "2026-10-01T08:00:00+07:00")
        @NotNull(message = "Departure time is required")
        OffsetDateTime departureAt,

        @Schema(description = "Scheduled arrival time; must be after departure time when provided",
                example = "2026-10-01T16:00:00+07:00")
        @NotNull(message = "Arrival time is required")
        OffsetDateTime arrivalAt,

        @Schema(description = "Trip status", example = "SCHEDULED")
        @NotNull(message = "Trip status is required")
        TripStatus status,

        @Schema(description = "Time when booking opens", example = "2026-09-01T00:00:00Z")
        Instant bookingOpenAt,

        @Schema(description = "Time when booking closes; must be after booking open time when both are provided",
                example = "2026-10-01T07:30:00Z")
        Instant bookingCloseAt,

        @Schema(description = "Origin station for a direct trip")
        UUID originStationId,

        @Schema(description = "Destination station for a direct trip")
        UUID destinationStationId,

        @Size(min = 2)
        List<@NotNull @Valid TripStopCreateRequest> stops,


        @NotEmpty
        List<@NotNull @Valid TripFareCreateRequest> fares
) {
    public TripCreateRequest {
        if (tripCode != null) {
            tripCode = tripCode.trim().toUpperCase();
        }
    }

    @AssertTrue(message = "Provide distinct origin and destination stations, or legacy stop schedules")
    public boolean isJourneyProvided() {
        if (originStationId != null || destinationStationId != null) {
            return originStationId != null && destinationStationId != null
                    && !originStationId.equals(destinationStationId) && stops == null;
        }
        return stops != null && stops.size() >= 2;
    }

    @AssertTrue(message = "Arrival time must be after departure time")
    public boolean isArrivalAfterDeparture() {
        return arrivalAt == null || departureAt == null || arrivalAt.isAfter(departureAt);
    }

    @AssertTrue(message = "Booking close time must be after booking open time")
    public boolean isBookingWindowValid() {
        return bookingOpenAt == null || bookingCloseAt == null || bookingCloseAt.isAfter(bookingOpenAt);
    }
}
