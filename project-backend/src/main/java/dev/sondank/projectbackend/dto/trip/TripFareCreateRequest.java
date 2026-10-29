package dev.sondank.projectbackend.dto.trip;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TripFareCreateRequest(
        @Positive
        int originSequence,

        @Positive
        int destinationSequence,

        @NotBlank
        @Size(max = 20)
        String seatClass,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 10, fraction = 2)
        BigDecimal amount
) {}