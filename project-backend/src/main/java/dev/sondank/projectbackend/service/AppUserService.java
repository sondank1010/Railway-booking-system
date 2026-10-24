package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.appuser.AppUserCreateRequest;
import dev.sondank.projectbackend.dto.appuser.AppUserResponse;
import dev.sondank.projectbackend.dto.appuser.AppUserUpdateRequest;
import dev.sondank.projectbackend.mapper.AppUserMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import dev.sondank.projectbackend.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class  AppUserService {
    private final AppUserRepository appUserRepository;
    private final AppUserMapper appUserMapper;

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<AppUserResponse> getAllUser(String externalSubject, String email, AppUserStatus status ) {
        return appUserRepository.findAll()
                .stream()
                .filter(appUser -> externalSubject == null || externalSubject.equalsIgnoreCase(appUser.getExternalSubject()))
                .filter(appUser -> status == null || appUser.getStatus().equals(status))
                .filter(appUser -> email == null || email.equalsIgnoreCase(appUser.getEmail()))
                .map(appUserMapper::toDto)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public AppUserResponse getUserById(UUID id) {
        return appUserMapper.toDto(findUserById(id));

    }


    @Transactional(readOnly = true)
    public AppUser requireActiveUser(UUID userId) {
        AppUser appUser = findUserById(userId);

        if (appUser.getStatus() != AppUserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User is not active"
            );
        }

        return appUser;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AppUserResponse createUser(AppUserCreateRequest request) {
        if (appUserRepository.existsByEmail(request.email()) || appUserRepository.existsByExternalSubject(request.externalSubject())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User email already exists");
        }

        Instant now = Instant.now();
        AppUser appUser = appUserMapper.toEntity(request);
        appUser.setRole(AppUserRole.USER);
        appUser.setCreatedAt(now);
        appUser.setUpdatedAt(now);
        return appUserMapper.toDto(appUserRepository.save(appUser));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AppUserResponse updateUser(UUID id, AppUserUpdateRequest request) {
        if (!request.hasAnyField()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field must be provided for update");
        }

        AppUser appUser = findUserById(id);
        if (request.isEmailProvided()) {
            requireNonBlank(request.getEmail(), "Email");
            if (!request.getEmail().equals(appUser.getEmail()) && appUserRepository.existsByEmail(request.getEmail())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "User email already exists");
            }
            appUser.setEmail(request.getEmail());
        }
        if (request.isPhoneProvided()) {
            appUser.setPhone(request.getPhone());
        }
        if (request.isFirstNameProvided()) {
            requireNonBlank(request.getFirstName(), "First name");
            appUser.setFirstName(request.getFirstName());
        }
        if (request.isLastNameProvided()) {
            requireNonBlank(request.getLastName(), "Last name");
            appUser.setLastName(request.getLastName());
        }
        if (request.isStatusProvided()) {
            if (request.getStatus() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status is required");
            }
            appUser.setStatus(request.getStatus());
        }

        appUser.setUpdatedAt(Instant.now());
        return appUserMapper.toDto(appUserRepository.save(appUser));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(UUID id) {
        AppUser appUser = findUserById(id);
        try {
            appUserRepository.delete(appUser);
            appUserRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User cannot be deleted because it is in use", exception);
        }
    }

    private AppUser findUserById(UUID id) {
        return appUserRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
    }


}
