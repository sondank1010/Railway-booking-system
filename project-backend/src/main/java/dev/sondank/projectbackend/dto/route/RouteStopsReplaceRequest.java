package dev.sondank.projectbackend.dto.route;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record RouteStopsReplaceRequest(
        @NotEmpty(message = "Route must contain at least one stop")
        List<@Valid RouteStopCreateRequest> stops
) {}