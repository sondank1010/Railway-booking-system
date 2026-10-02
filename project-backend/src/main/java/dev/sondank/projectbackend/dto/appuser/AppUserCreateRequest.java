package dev.sondank.projectbackend.dto.appuser;

import dev.sondank.projectbackend.model.enums.AppUserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request body for creating an application user")
public record AppUserCreateRequest(
        @Schema(description = "Immutable external username/identity subject", example = "auth0|01JABCDEF")
        @Nullable
        @Size(max = 150, message = "External subject must not exceed 150 characters")
        String externalSubject,

        @Schema(description = "Unique email address", example = "linh.nguyen@example.com")
        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @Schema(description = "Optional phone number in international format", example = "+84901234567")
        @Nullable
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        @Pattern(regexp = "^$|^[+0-9][0-9 .()-]*$", message = "Phone contains unsupported characters")
        String phone,

        @Schema(description = "User's first name", example = "Linh")
        @NotBlank(message = "First name must not be blank")
        @Size(max = 150, message = "First name must not exceed 150 characters")
        String firstName,

        @Schema(description = "User's last name", example = "Nguyen")
        @NotBlank(message = "Last name must not be blank")
        @Size(max = 150, message = "Last name must not exceed 150 characters")
        String lastName,

        @Schema(description = "Account status", example = "ACTIVE", defaultValue = "ACTIVE")
        @Nullable
        AppUserStatus status

) {
    public AppUserCreateRequest {
        externalSubject = trimToNull(externalSubject);
        email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        phone = trimToNull(phone);
        firstName = firstName == null ? null : firstName.trim();
        lastName = lastName == null ? null : lastName.trim();
        if (status == null) {
            status = AppUserStatus.ACTIVE;
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
