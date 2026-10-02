package dev.sondank.projectbackend.dto.route;


import dev.sondank.projectbackend.dto.station.StationRouteResponse;

import java.util.UUID;

public record RouteStopResponse(
        UUID id,
        UUID routeId,
        StationRouteResponse station,
        int stopSequence

) {}