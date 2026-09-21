package dev.sondank.projectbackend.dto.vehiclesection;

import dev.sondank.projectbackend.model.enums.SeatType;


import java.util.UUID;

public record SeatResponse(
        UUID id,
        UUID sectionId,
        String seatLabel,
        String seatClass,
        SeatType seatType,
        Integer rowNumber,
        Integer columnNumber,
        boolean active
) {}