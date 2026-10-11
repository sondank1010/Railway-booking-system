package dev.sondank.projectbackend.dto.appuser;

import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO for {@link dev.sondank.projectbackend.model.AppUser}
 */
public record AppUserResponse(
        UUID id,
        String externalSubject,
        String email,
        String phone,
        String firstName,
        String lastName,
        AppUserStatus status,
        AppUserRole role,
        Instant createdAt,
        Instant updatedAt)  {
}
