package dev.sondank.projectbackend.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class SupabaseAuthException extends ApiException {

    private final String providerCode;

    public SupabaseAuthException(
            HttpStatus status,
            String code,
            String message,
            String providerCode
    ) {
        super(status, code, message);
        this.providerCode = providerCode;
    }
}