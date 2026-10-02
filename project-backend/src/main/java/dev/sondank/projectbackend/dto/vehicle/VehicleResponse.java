package dev.sondank.projectbackend.dto.vehicle;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;


public record VehicleResponse(
        UUID id,
        String code,
        String name,
        VehicleType vehicleType,
        String operator,
        VehicleStatus status,
        Instant createdAt,
        Instant updatedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<VehicleSectionResponse> sections
) {
}
