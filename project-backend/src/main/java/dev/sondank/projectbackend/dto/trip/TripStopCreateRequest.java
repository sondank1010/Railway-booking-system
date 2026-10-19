package dev.sondank.projectbackend.dto.trip;

import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record TripStopCreateRequest(
        @Positive
        int stopSequence,

        Instant arriveAt,

        Instant departureAt
) {

}