package dev.sondank.projectbackend.dto.payment;

import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.model.enums.PaymentStatus;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO for {@link Payment}
 */
public record PaymentResponse(
        UUID id,
        UUID bookingId,
        String provider,
        BigDecimal amount,
        PaymentStatus status,
        String failureReason,
        Instant paidAt,
        Instant createdAt,
        Instant updatedAt
) implements Serializable {
}