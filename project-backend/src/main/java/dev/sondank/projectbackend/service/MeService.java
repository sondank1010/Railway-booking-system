package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.auth.AuthService;
import dev.sondank.projectbackend.dto.appuser.MeDTO.*;
import dev.sondank.projectbackend.dto.appuser.ProfileUpdateRequest;
import dev.sondank.projectbackend.dto.auth.SupabaseDTO.SupabaseUserResponse;
import dev.sondank.projectbackend.exception.ApiException;
import dev.sondank.projectbackend.mapper.AppUserMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import dev.sondank.projectbackend.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MeService {

    private final AppUserRepository appUserRepository;
    private final AppUserMapper appUserMapper;
    private final AuthService authService;

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public MeResponse getMe(Jwt jwt) {
        String subject = requireSubject(jwt);

        AppUser appUser = appUserRepository
                .findByExternalSubject(subject)
                .orElseThrow(this::profileNotFound);

        requireActive(appUser);

        return appUserMapper.toMeResponse(appUser);
    }

    /*
     * Không mở transaction bao quanh cả method:
     * việc gọi Supabase không cần giữ transaction PostgreSQL.
     *
     * Repository mở transaction riêng cho statement INSERT.
     */
    @PreAuthorize("isAuthenticated()")
    public ProfileCreationResult createProfile(
            Jwt jwt,
            ProfileCreateRequest request
    ) {
        String subject = requireSubject(jwt);

        Optional<AppUser> existing =
                appUserRepository.findByExternalSubject(subject);

        if (existing.isPresent()) {
            AppUser appUser = existing.get();
            requireActive(appUser);

            // Không áp dụng dữ liệu request lên profile đã có.
            return new ProfileCreationResult(
                    false,
                    appUserMapper.toMeResponse(appUser)
            );
        }

        SupabaseUserResponse identity =
                authService.requireVerifiedUser(jwt);

        String email = identity.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (email.length() > 255) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "EMAIL_TOO_LONG",
                    "Email must not exceed 255 characters"
            );
        }

        int inserted = appUserRepository.insertProfileIfAbsent(
                UUID.randomUUID(),
                subject,
                email,
                request.firstName(),
                request.lastName(),
                request.phone(),
                Instant.now()
        );

        /*
         * INSERT đã kết thúc transaction trước khi truy vấn này chạy.
         *
         * Nếu request khác vừa tạo cùng subject, lấy profile đó.
         * Nếu chỉ trùng email với subject khác, không tìm thấy subject này.
         */
        AppUser appUser = appUserRepository
                .findByExternalSubject(subject)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.CONFLICT,
                        "PROFILE_EMAIL_CONFLICT",
                        "Email is already associated with another profile"
                ));

        requireActive(appUser);

        return new ProfileCreationResult(
                inserted == 1,
                appUserMapper.toMeResponse(appUser)
        );
    }

    @Transactional
    @PreAuthorize("isAuthenticated()")
    public MeResponse updateProfile(
            Jwt jwt,
            ProfileUpdateRequest request
    ) {
        String subject = requireSubject(jwt);

        AppUser appUser = appUserRepository
                .findByExternalSubjectForUpdate(subject)
                .orElseThrow(this::profileNotFound);

        requireActive(appUser);

        if (!request.hasAnyField()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "EMPTY_PROFILE_UPDATE",
                    "At least one field must be provided"
            );
        }

        if (request.isFirstNameProvided()) {
            requireNonBlank(request.getFirstName(), "First name");
            appUser.setFirstName(request.getFirstName());
        }

        if (request.isLastNameProvided()) {
            requireNonBlank(request.getLastName(), "Last name");
            appUser.setLastName(request.getLastName());
        }

        if (request.isPhoneProvided()) {
            appUser.setPhone(request.getPhone());
        }

        appUser.setUpdatedAt(Instant.now());

        return appUserMapper.toMeResponse(
                appUserRepository.save(appUser)
        );
    }

    private String requireSubject(Jwt jwt) {
        String subject = jwt.getSubject();

        if (subject == null || subject.isBlank() || subject.length() > 150) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_IDENTITY",
                    "Token does not contain a valid subject"
            );
        }

        return subject;
    }

    private void requireActive(AppUser appUser) {
        if (appUser.getStatus() != AppUserStatus.ACTIVE) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "PROFILE_NOT_ACTIVE",
                    "Profile is locked or inactive"
            );
        }
    }

    private ApiException profileNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "PROFILE_NOT_FOUND",
                "Please complete your profile"
        );
    }

    private void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PROFILE_FIELD",
                    fieldName + " must not be blank"
            );
        }
    }
}