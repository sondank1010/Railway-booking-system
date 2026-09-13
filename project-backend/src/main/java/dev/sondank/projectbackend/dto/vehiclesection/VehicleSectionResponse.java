package dev.sondank.projectbackend.dto.vehiclesection;

import dev.sondank.projectbackend.model.enums.VehicleSectionType;


import java.util.UUID;

public record VehicleSectionResponse(
    UUID id,
    UUID vehicleId,
    String code,
    String name,
    VehicleSectionType sectionType,
    int displayOrder


) {
}
