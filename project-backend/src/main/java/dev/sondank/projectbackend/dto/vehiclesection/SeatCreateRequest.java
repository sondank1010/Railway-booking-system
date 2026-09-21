package dev.sondank.projectbackend.dto.vehiclesection;

import dev.sondank.projectbackend.model.enums.SeatType;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SeatCreateRequest(
        @NotBlank @Size(max = 20) String seatLabel,
        @NotBlank @Size(max = 20) String seatClass,
        @NotNull SeatType seatType,
        @Positive Integer rowNumber,
        @Positive Integer columnNumber,

        @Nullable
        Boolean isActive
) {
    public SeatCreateRequest {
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

        if (isActive == null) {
            isActive = true;
        }
    }
}