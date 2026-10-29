package dev.sondank.projectbackend.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public final class SupabaseDTO {

    private SupabaseDTO() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SupabaseTokenResponse(
            @JsonProperty("access_token")
            String accessToken,

            @JsonProperty("refresh_token")
            String refreshToken,

            @JsonProperty("token_type")
            String tokenType,

            @JsonProperty("expires_in")
            Long expiresIn
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SupabaseUserResponse(
            String id,
            String email,

            @JsonProperty("email_confirmed_at")
            Instant emailConfirmedAt,

            @JsonProperty("is_anonymous")
            Boolean anonymous
    ) {
    }
}