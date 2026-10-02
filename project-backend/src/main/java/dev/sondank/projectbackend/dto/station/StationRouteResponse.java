package dev.sondank.projectbackend.dto.station;

import dev.sondank.projectbackend.model.enums.StationType;

public record StationRouteResponse(
        String code,
        String name,
        StationType stationType,
        String address,
        String city,
        Boolean isActive
) {
}
