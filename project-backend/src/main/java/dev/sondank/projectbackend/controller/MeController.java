package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.appuser.MeDTO.*;
import dev.sondank.projectbackend.dto.appuser.ProfileUpdateRequest;
import dev.sondank.projectbackend.service.MeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/me")
public class MeController {

    private final MeService meService;

    @GetMapping
    public ResponseEntity<MeResponse> getMe(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(meService.getMe(jwt));
    }

    @PostMapping("/profile")
    public ResponseEntity<MeResponse> createProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileCreateRequest request
    ) {
        ProfileCreationResult result =
                meService.createProfile(jwt, request);

        HttpStatus status = result.created()
                ? HttpStatus.CREATED
                : HttpStatus.OK;

        return ResponseEntity.status(status).body(result.profile());
    }

    @PatchMapping("/profile")
    public ResponseEntity<MeResponse> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileUpdateRequest request
    ) {
        return ResponseEntity.ok(
                meService.updateProfile(jwt, request)
        );
    }
}