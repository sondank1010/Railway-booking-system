package dev.sondank.projectbackend.dto.station;

import dev.sondank.projectbackend.model.enums.StationType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request body for creating a station")
public record StationCreateRequest(
        @Schema(description = "Unique station code", example = "HNI")
        @NotBlank(message = "Station code must not be blank")
        @Size(max = 30, message = "Station code must not exceed 30 characters")
        String code,

        @Schema(description = "Station name", example = "Hanoi Railway Station")
        @NotBlank(message = "Station name must not be blank")
        @Size(max = 150, message = "Station name must not exceed 150 characters")
        String name,

        @Schema(description = "Station type", example = "RAILWAY")
        @NotNull(message = "Station type is required")
        StationType stationType,

        @Schema(description = "Station address", example = "120 Le Duan Street")
        @Size(max = 255, message = "Station address must not exceed 255 characters")
        String address,

        @Schema(description = "City where the station is located", example = "Hanoi")
        @NotBlank(message = "Station city must not be blank")
        @Size(max = 100, message = "Station city must not exceed 100 characters")
        String city,

        @Schema(description = "Whether the station is active", example = "true")
        @Nullable
        Boolean isActive
) {
    public StationCreateRequest {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }
        if (address != null) {
            address = address.trim();
        }
        if (city != null) {
            city = city.trim();
        }
        if (isActive == null) {
            isActive = true;
        }
    }
}
