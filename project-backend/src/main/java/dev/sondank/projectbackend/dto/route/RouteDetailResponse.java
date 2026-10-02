package dev.sondank.projectbackend.dto.route;

import dev.sondank.projectbackend.model.enums.TransportType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RouteDetailResponse(
        UUID id,
        String code,
        String name,
        TransportType transportType,
        String description,
        Boolean isActive,
        Instant createdAt,
        Instant updatedAt,
        List<RouteStopResponse> stops
) {}
