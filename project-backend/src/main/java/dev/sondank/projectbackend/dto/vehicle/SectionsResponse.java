package dev.sondank.projectbackend.dto.vehicle;

import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import org.springframework.data.domain.Page;

public record SectionsResponse(
        VehicleResponse vehicle,
        Page<VehicleSectionResponse> sections
) {
}
