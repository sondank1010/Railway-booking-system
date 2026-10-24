package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.exception.ApiException;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import dev.sondank.projectbackend.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
// lay UUID tu spring security thay vi tu khai bao roi tuyen vao ham
public class CurrentUserService {

    private final AppUserRepository appUserRepository;

    @Transactional(readOnly = true)
    public AppUser requireActiveUser() {
        String subject = getSubject();

        AppUser user = appUserRepository
                .findByExternalSubject(subject)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "PROFILE_NOT_FOUND",
                        "Please complete your profile"
                ));

        if (user.getStatus() != AppUserStatus.ACTIVE) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "PROFILE_NOT_ACTIVE",
                    "Profile is locked or inactive"
            );
        }

        return user;
    }

    private static @NonNull String getSubject() {
        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken token)
                || !authentication.isAuthenticated()) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "Authentication is required"
            );
        }

        String subject = token.getToken().getSubject();

        if (subject == null || subject.isBlank()) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_IDENTITY",
                    "Token does not contain a valid subject"
            );
        }
        return subject;
    }
}