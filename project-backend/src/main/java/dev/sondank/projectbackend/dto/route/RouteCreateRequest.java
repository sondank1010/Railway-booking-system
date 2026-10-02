package dev.sondank.projectbackend.dto.route;

import dev.sondank.projectbackend.model.enums.TransportType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Request body for creating a transport route")
public record RouteCreateRequest(
        @Schema(description = "Unique route code", example = "SE1-HNI-SGN")
        @NotBlank(message = "Route code must not be blank")
        @Size(max = 30, message = "Route code must not exceed 50 characters")
        String code,

        @Schema(description = "Route name", example = "Hanoi - Ho Chi Minh City")
        @NotBlank(message = "Route name must not be blank")
        @Size(max = 150, message = "Route name must not exceed 150 characters")
        String name,

        @Schema(description = "Transport type. Defaults to RAILWAY when omitted", example = "RAILWAY")
        TransportType transportType,

        @Schema(description = "Optional route description", example = "North-South railway route")
        @Size(max = 1_000, message = "Route description must not exceed 1000 characters")
        String description,

        @Nullable
        Boolean isActive,

        @Schema(description = "Ordered stops on the route")
        @NotEmpty(message = "Route must contain at least one stop")
        List<@Valid RouteStopCreateRequest> stops
) {
    public RouteCreateRequest {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }
        if (description != null) {
            description = description.trim();
        }
        if (transportType == null) {
            transportType = TransportType.RAILWAY;
        }

        if(isActive == null) {
            isActive = true;
        }
    }
}
