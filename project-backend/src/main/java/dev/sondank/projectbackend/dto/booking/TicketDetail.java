package dev.sondank.projectbackend.dto.booking;

import dev.sondank.projectbackend.model.enums.TicketStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Ticket representing one passenger, seat and trip segment")
public record TicketDetail(

        @Schema(description = "Ticket identifier")
        UUID id,

        @Schema(
                description = "Passenger identifier associated with this ticket"
        )
        UUID passengerId,

        @Schema(description = "Trip identifier")
        UUID tripId,

        @Schema(description = "Trip seat identifier")
        UUID tripSeatId,

        @Schema(description = "Origin trip stop identifier")
        UUID originStopId,

        @Schema(description = "Destination trip stop identifier")
        UUID destinationStopId,

        @Schema(
                description = "Origin stop sequence captured when the ticket was created",
                example = "1",
                minimum = "1"
        )
        Integer originSequence,

        @Schema(
                description = "Destination stop sequence captured when the ticket was created",
                example = "4",
                minimum = "1"
        )
        Integer destinationSequence,

        @Schema(
                description = "Seat label captured when the ticket was created",
                example = "A01"
        )
        String seatLabel,

        @Schema(
                description = "Ticket price captured when the ticket was created",
                example = "250000.00",
                minimum = "0"
        )
        BigDecimal priceAmount,

        @Schema(
                description = "Current ticket status",
                example = "HELD"
        )
        TicketStatus status,

        @Schema(
                description = "Time until which the seat is held",
                nullable = true
        )
        Instant heldUntil,

        @Schema(description = "Time when the ticket was created")
        Instant createdAt,

        @Schema(
                description = "Time when the ticket was last updated",
                nullable = true
        )
        Instant updatedAt,

        @Schema(
                description = "Unique ticket code",
                example = "TK-000001",
                pattern = "^TK-[0-9]{6,19}$"
        )
        String ticketCode



) {
}