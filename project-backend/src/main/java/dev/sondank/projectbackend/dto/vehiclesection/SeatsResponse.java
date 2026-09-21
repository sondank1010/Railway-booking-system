package dev.sondank.projectbackend.dto.vehiclesection;

import org.springframework.data.domain.Page;

public record SeatsResponse(
        VehicleSectionResponse section,
        Page<SeatResponse> seats
) {
}
