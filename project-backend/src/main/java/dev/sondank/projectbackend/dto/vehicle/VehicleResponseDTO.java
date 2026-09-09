package dev.sondank.projectbackend.dto.vehicle;

import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;

import java.time.Instant;
import java.util.UUID;


public record VehicleResponseDTO(
        UUID id,
        String code,
        String name,
        VehicleType vehicleType,
        String operator,
        VehicleStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
