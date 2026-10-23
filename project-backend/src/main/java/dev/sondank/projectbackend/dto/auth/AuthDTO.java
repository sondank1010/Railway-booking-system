package dev.sondank.projectbackend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public final class AuthDTO {

    private AuthDTO() {
    }

    public record LoginRequest(
            @NotBlank
            @Email
            @Size(max = 255)
            String email,

            @NotBlank
            String password
    ) {
        public LoginRequest {
            email = normalizeEmail(email);
        }
    }

    public record RegisterRequest(
            @NotBlank
            @Email
            @Size(max = 255)
            String email,

            @NotBlank
            @Size(min = 8, max = 128)
            String password
    ) {
        public RegisterRequest {
            email = normalizeEmail(email);
        }
    }

    public record VerifyEmailRequest(
            @NotBlank
            @Email
            @Size(max = 255)
            String email,

            @NotBlank
            @Pattern(
                    regexp = "[0-9]{6,10}",
                    message = "OTP must contain 6 to 10 digits"
            )
            String otp
    ) {
        public VerifyEmailRequest {
            email = normalizeEmail(email);
        }
    }

    public record RefreshRequest(
            @NotBlank
            String refreshToken
    ) {
    }

    public record ForgotPasswordRequest(
            @NotBlank
            @Email
            @Size(max = 255)
            String email
    ) {
        public ForgotPasswordRequest {
            email = normalizeEmail(email);
        }
    }

    public record ResetPasswordRequest(
            @NotBlank
            @Email
            @Size(max = 255)
            String email,

            @NotBlank
            @Pattern(
                    regexp = "[0-9]{6,10}",
                    message = "OTP must contain 6 to 10 digits"
            )
            String otp,

            @NotBlank
            @Size(min = 8, max = 128)
            String newPassword
    ) {
        public ResetPasswordRequest {
            email = normalizeEmail(email);
        }
    }

    public record TokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn
    ) {
    }

    public record MessageResponse(
            String message
    ) {
    }

    private static String normalizeEmail(String email) {
        return email == null
                ? null
                : email.trim().toLowerCase(Locale.ROOT);
    }
}