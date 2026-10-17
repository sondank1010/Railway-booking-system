package dev.sondank.projectbackend.dto.booking;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;


import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Schema(description = "Request body for creating a booking")
public record BookingCreateRequest(

        @Schema(
                description = "Trip selected for this booking",
                example = "9c7e2f10-6a0a-4a80-bf11-123456789abc",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Trip is required")
        UUID tripId,

        @Schema(
                description = "Origin trip stop identifier; this is trip_stop.id, not station.id",
                example = "cc23a6cc-6c34-4e62-b6e9-90b5f7226181",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Origin stop is required")
        UUID originStopId,

        @Schema(
                description = "Destination trip stop identifier; this is trip_stop.id, not station.id",
                example = "73ce46df-1a81-4443-ad71-c36fc589ed56",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Destination stop is required")
        UUID destinationStopId,

        @Schema(
                description = "Passengers and their selected trip seats",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotEmpty(message = "At least one passenger is required")
        @Valid
        List< @NotNull(message = "Passenger is required")
        @Valid PassengerRequest> passengers

) {

    public BookingCreateRequest {
        if (passengers != null) {
            passengers = java.util.Collections.unmodifiableList(
                    new java.util.ArrayList<>(passengers)
            );
        }
    }

    @JsonIgnore
    @AssertTrue(message = "Origin stop and destination stop must be different")
    public boolean isSegmentValid() {
        return originStopId == null
                || !originStopId.equals(destinationStopId);
    }

    @JsonIgnore
    @AssertTrue(message = "The same trip seat cannot be selected more than once")
    public boolean hasDistinctTripSeats() {
        if (passengers == null) {
            return true;
        }

        List<UUID> seatIds = passengers.stream()
                .filter(Objects::nonNull)
                .map(PassengerRequest::tripSeatId)
                .filter(Objects::nonNull)
                .toList();

        return seatIds.size() == new HashSet<>(seatIds).size();
    }


}