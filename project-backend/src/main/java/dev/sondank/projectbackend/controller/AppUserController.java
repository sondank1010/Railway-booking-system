package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.appuser.AppUserCreateRequest;
import dev.sondank.projectbackend.dto.appuser.AppUserResponse;
import dev.sondank.projectbackend.dto.appuser.AppUserUpdateRequest;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import dev.sondank.projectbackend.service.AppUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app-users")
public class AppUserController {
    private final AppUserService appUserService;

    @GetMapping
    public ResponseEntity<List<AppUserResponse>> getAllAppUsers(
            @RequestParam(name = "externalSubject", required = false) String externalSubject,
            @RequestParam(name = "email", required = false) String email,
            @RequestParam(name = "status", required = false) AppUserStatus status
    ) {
        return ResponseEntity.ok(appUserService.getAllUser(externalSubject, email, status));
    }

    @PostMapping
    public ResponseEntity<AppUserResponse> createAppUser(@RequestBody @Valid AppUserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appUserService.createUser(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppUserResponse> getAppUserById(@PathVariable UUID id) {
        return ResponseEntity.ok(appUserService.getUserById(id));
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<AppUserResponse> updateAppUser(@PathVariable UUID userId, @RequestBody @Valid AppUserUpdateRequest request) {
        return ResponseEntity.ok(appUserService.updateUser(userId, request));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteAppUser(@PathVariable UUID userId) {
        appUserService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

}
