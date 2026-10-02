package dev.sondank.projectbackend.dto.route;

import jakarta.validation.constraints.Size;

public record RouteUpdateRequest(
        @Size(min = 1, max = 30, message = "Route code must be between 1 and 30 characters")
        String code,

        @Size(min = 1, max = 150, message = "Route name must be between 1 and 150 characters")
        String name,

        @Size(max = 1_000, message = "Route description must not exceed 1000 characters")
        String description,

        Boolean isActive
) {
    public RouteUpdateRequest {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }
        if (description != null) {
            description = description.trim();
        }
    }
}