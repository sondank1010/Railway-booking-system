package dev.sondank.projectbackend.dto.booking;

import dev.sondank.projectbackend.model.enums.PassengerType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.*;

import java.util.UUID;

@Schema(description = "One passenger and the trip seat selected for that passenger")
public record PassengerRequest(

        @Schema(
                description = "Selected trip seat identifier; this is trip_seat.id",
                example = "0a1b2c3d-4e5f-6789-abcd-123456789abc",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Trip seat is required")
        UUID tripSeatId,

        @Schema(
                description = "Passenger first name",
                example = "Van An",
                maxLength = 150,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Passenger first name must not be blank")
        @Size(
                max = 150,
                message = "Passenger first name must not exceed 150 characters"
        )
        String firstName,

        @Schema(
                description = "Passenger last name",
                example = "Nguyen",
                maxLength = 150,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Passenger last name must not be blank")
        @Size(
                max = 150,
                message = "Passenger last name must not exceed 150 characters"
        )
        String lastName,

        @Schema(
                description = "Passenger identity number",
                example = "012345678901",
                maxLength = 150,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Passenger identity number must not be blank")
        @Size(
                max = 150,
                message = "Passenger identity number must not exceed 150 characters"
        )
        String identityNumber,

        @Schema(
                description = "Passenger category",
                example = "ADULT",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Passenger type is required")
        PassengerType passengerType,

        @Schema(
                description = "Optional passenger phone number",
                example = "+84901234567",
                maxLength = 30,
                nullable = true
        )
        @Nullable
        @Size(
                max = 30,
                message = "Passenger phone must not exceed 30 characters"
        )
        @Pattern(
                regexp = "^$|^[+0-9][0-9 .()-]*$",
                message = "Passenger phone contains unsupported characters"
        )
        String phone,

        @Schema(
                description = "Optional passenger email address",
                example = "passenger@example.com",
                maxLength = 255,
                nullable = true
        )
        @Nullable
        @Email(message = "Passenger email must be a valid email address")
        @Size(
                max = 255,
                message = "Passenger email must not exceed 255 characters"
        )
        String email

) {
    public PassengerRequest {
        firstName = trimRequired(firstName);
        lastName = trimRequired(lastName);
        identityNumber = trimRequired(identityNumber);
        phone = trimToNull(phone);
        email = trimToNull(email);

        if (email != null) {
            email = email.toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static String trimRequired(String value) {
        return value == null ? null : value.trim();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}