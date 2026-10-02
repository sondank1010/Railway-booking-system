package dev.sondank.projectbackend.dto.seattemplate;

import dev.sondank.projectbackend.model.enums.SeatType;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SeatTemplateUpdateRequest(
        @Size(max = 20) String seatLabel,
        @Size(max = 20) String seatClass,
        SeatType seatType,
        @Positive Integer rowNumber,
        @Positive Integer columnNumber,
        Boolean active
) {
    public SeatTemplateUpdateRequest {
        if (seatLabel != null) {
            seatLabel = seatLabel.trim().toUpperCase();
        }

        if (seatClass != null) {
            seatClass = seatClass.trim().toUpperCase();
        }

        if (rowNumber != null && rowNumber <= 0) {
            throw new IllegalArgumentException("Row number must be positive");
        }

        if (columnNumber != null && columnNumber <= 0) {
            throw new IllegalArgumentException("Column number must be positive");
        }
    }
}