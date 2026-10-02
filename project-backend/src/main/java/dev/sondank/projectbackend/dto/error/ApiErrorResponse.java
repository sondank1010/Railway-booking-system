package dev.sondank.projectbackend.dto.error;

import java.util.List;

public record ApiErrorResponse(
        int status,
        String code,
        String message,
        String path,
        List<FieldViolation> violations
) {
}
