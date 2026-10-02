package dev.sondank.projectbackend.dto.route;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

@Schema(description = "A station and its position within a route")
public record RouteStopCreateRequest(
        @Schema(description = "Station identifier", example = "8d7f1f46-8041-4a50-9639-aebf79ccf871")
        @NotNull(message = "Station is required")
        UUID stationId,

        @Schema(description = "One-based position of the station on the route", example = "1")
        @NotNull(message = "Stop sequence is required")
        @Positive(message = "Stop sequence must be positive")
        Integer stopSequence
) {
}
