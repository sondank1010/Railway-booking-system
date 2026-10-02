package dev.sondank.projectbackend.dto.vehiclesection;

import dev.sondank.projectbackend.model.enums.VehicleSectionType;
import jakarta.validation.constraints.Size;

public record VehicleSectionUpdateRequest(
    @Size(max = 30, message = "Section code must not exceed 30 characters")
    String code,

    @Size(max = 100, message = "Section name must not exceed 100 characters")
    String name,

    VehicleSectionType sectionType,

    Integer displayOrder
) {
    public VehicleSectionUpdateRequest {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }

    }
}
