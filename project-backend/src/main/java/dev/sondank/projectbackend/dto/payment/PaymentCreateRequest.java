package dev.sondank.projectbackend.dto.payment;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PaymentCreateRequest(
        @NotBlank
        String provider,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 10, fraction = 2)
        BigDecimal amount
) {}