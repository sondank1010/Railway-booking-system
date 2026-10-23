package dev.sondank.projectbackend.dto.appuser;

import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class MeDTO {

    private MeDTO() {
    }

    public record ProfileCreateRequest(
            @NotBlank
            @Size(max = 150)
            String firstName,

            @NotBlank
            @Size(max = 150)
            String lastName,

            @Size(max = 30)
            @Pattern(
                    regexp = "^[+0-9][0-9 .()-]*$",
                    message = "Phone contains unsupported characters"
            )
            String phone
    ) {
        public ProfileCreateRequest {
            firstName = firstName == null ? null : firstName.trim();
            lastName = lastName == null ? null : lastName.trim();
            phone = trimToNull(phone);
        }
    }

    public record MeResponse(
            UUID id,
            String email,
            String firstName,
            String lastName,
            String phone,
            AppUserRole role,
            AppUserStatus status
    ) {
    }

   //Service and Controller only (khong de lo ra ngoai)
    public record ProfileCreationResult(
            boolean created,
            MeResponse profile
    ) {
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}