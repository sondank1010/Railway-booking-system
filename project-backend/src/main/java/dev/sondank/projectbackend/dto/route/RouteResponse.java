package dev.sondank.projectbackend.dto.route;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.sondank.projectbackend.model.enums.TransportType;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for {@link dev.sondank.projectbackend.model.Route}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RouteResponse(
        UUID id, String code, String name, TransportType transportType, String description,
                            boolean isActive, Instant createdAt, Instant updatedAt) {
}