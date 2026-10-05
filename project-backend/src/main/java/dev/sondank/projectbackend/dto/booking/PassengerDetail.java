package dev.sondank.projectbackend.dto.booking;

import dev.sondank.projectbackend.model.enums.PassengerType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Passenger stored as a snapshot in the booking")
public record PassengerDetail(

        @Schema(description = "Passenger identifier")
        UUID id,

        @Schema(description = "Passenger first name")
        String firstName,

        @Schema(description = "Passenger last name")
        String lastName,

        @Schema(description = "Passenger identity number")
        String identityNumber,

        @Schema(description = "Passenger category", example = "ADULT")
        PassengerType passengerType,

        @Schema(description = "Passenger phone", nullable = true)
        String phone,

        @Schema(description = "Passenger email", nullable = true)
        String email,

        @Schema(description = "Time when the passenger snapshot was created")
        Instant createdAt

) {
}