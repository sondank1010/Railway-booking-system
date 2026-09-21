package dev.sondank.projectbackend.dto.seattemplate;

import java.util.UUID;

public record SeatTemplateResponse(
        UUID id,
        UUID sectionId,
        String seatLabel,
        String seatClass,
        String seatType,
        Integer rowNumber,
        Integer columnNumber,
        Boolean active
) {
}
