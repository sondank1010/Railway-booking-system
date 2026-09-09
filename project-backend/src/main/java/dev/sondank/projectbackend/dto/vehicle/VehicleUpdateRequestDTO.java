package dev.sondank.projectbackend.dto.vehicle;

import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import jakarta.validation.constraints.Size;

public record VehicleUpdateRequestDTO(
        @Size(max = 40, message = "Vehicle code must not exceed 40 characters")
        String code,

        @Size(max = 100, message = "Vehicle name must not exceed 100 characters")
        String name,

        VehicleType vehicleType,

        @Size(max = 150, message = "Operator must not exceed 150 characters")
        String operator,

        VehicleStatus status
) {

    public VehicleUpdateRequestDTO {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }
        if (operator != null) {
            operator = operator.trim();
        }
    }
}
