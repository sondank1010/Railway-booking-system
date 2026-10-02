package dev.sondank.projectbackend.dto.station;

import dev.sondank.projectbackend.model.enums.StationType;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Size;

public record StationUpdateRequest(

        @Size(max = 30, message = "Station code must not exceed 30 characters")
        String code,

        @Size(max = 150, message = "Station name must not exceed 150 characters")
        String name,

        StationType stationType,

        @Size(max = 255, message = "Station address must not exceed 255 characters")
        String address,

        @Size(max = 100, message = "Station city must not exceed 100 characters")
        String city,

        Boolean isActive
) {
    public StationUpdateRequest {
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
    }
}
