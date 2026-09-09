package dev.sondank.projectbackend.dto.error;

public record FieldViolation(
        String field,
        String message
) {
}
