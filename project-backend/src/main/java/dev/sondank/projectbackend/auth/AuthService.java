package dev.sondank.projectbackend.auth;

import org.springframework.security.access.prepost.PreAuthorize;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.sondank.projectbackend.config.SupabaseProperties;
import dev.sondank.projectbackend.dto.auth.AuthDTO.*;
import dev.sondank.projectbackend.dto.auth.SupabaseDTO.*;
import dev.sondank.projectbackend.exception.ApiException;
import dev.sondank.projectbackend.exception.SupabaseAuthException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String REGISTER_MESSAGE =
            "Vui lòng kiểm tra email để tiếp tục đăng ký.";

    private static final String RECOVERY_MESSAGE =
            "Nếu tài khoản phù hợp tồn tại, hướng dẫn khôi phục "
                    + "sẽ được gửi qua email.";

    private static final Set<String> HIDDEN_REGISTER_CODES = Set.of(
            "user_banned",
            "over_email_send_rate_limit"
    );

    private static final Set<String> HIDDEN_RECOVERY_CODES = Set.of(
            "user_not_found",
            "email_not_confirmed",
            "user_banned",
            "over_email_send_rate_limit"
    );

    private final SupabaseProperties supabaseProperties;
    private final RestTemplate supabaseRestTemplate;
    private final ObjectMapper objectMapper;

    public TokenResponse login(LoginRequest request) {
        SupabaseTokenResponse response = exchange(
                HttpMethod.POST,
                "/token?grant_type=password",
                Map.of(
                        "email", request.email(),
                        "password", request.password()
                ),
                null,
                SupabaseTokenResponse.class
        );

        // Không tìm hoặc tạo AppUser ở đây.
        return toTokenResponse(response);
    }

    public MessageResponse register(RegisterRequest request) {
        try {
            JsonNode signup = exchange(
                    HttpMethod.POST,
                    UriComponentsBuilder.fromPath("/signup")
                            .queryParam("redirect_to", "{redirectTo}")
                            .encode()
                            .buildAndExpand(supabaseProperties.signupRedirectUrl())
                            .toUriString(),
                    Map.of(
                            "email", request.email(),
                            "password", request.password()
                    ),
                    null,
                    JsonNode.class
            );
            // Confirmed accounts may be returned as HTTP 200 with no identities.
            // Do not mistake this provider response for a newly registered user.
            JsonNode user = signup.hasNonNull("user") ? signup.get("user") : signup;
            JsonNode identities = user.path("identities");
            if (identities.isArray() && identities.isEmpty()) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "ACCOUNT_ALREADY_EXISTS",
                        "Account already exists"
                );
            }
        } catch (SupabaseAuthException ex) {
            if (!HIDDEN_REGISTER_CODES.contains(ex.getProviderCode())) {
                throw ex;
            }
        }

        // Không trả token, không tạo AppUser.
        return new MessageResponse(REGISTER_MESSAGE);
    }

    public TokenResponse verifyEmail(VerifyEmailRequest request) {
        SupabaseTokenResponse response = verifyOtp(
                request.email(),
                request.otp(),
                "signup"
        );

        return toTokenResponse(response);
    }

    public TokenResponse refresh(RefreshRequest request) {
        SupabaseTokenResponse response = exchange(
                HttpMethod.POST,
                "/token?grant_type=refresh_token",
                Map.of("refresh_token", request.refreshToken()),
                null,
                SupabaseTokenResponse.class
        );

        return toTokenResponse(response);
    }

    @PreAuthorize("isAuthenticated()")
    public void logout(String accessToken) {
        exchange(
                HttpMethod.POST,
                "/logout?scope=local",
                null,
                accessToken,
                Void.class
        );
    }

    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        try {
            exchange(
                    HttpMethod.POST,
                    "/recover",
                    Map.of("email", request.email()),
                    null,
                    Void.class
            );
        } catch (SupabaseAuthException ex) {
            if (!HIDDEN_RECOVERY_CODES.contains(ex.getProviderCode())) {
                throw ex;
            }
        }

        return new MessageResponse(RECOVERY_MESSAGE);
    }

    public void resetPassword(ResetPasswordRequest request) {
        // Nếu bước này thất bại, exception kết thúc method ngay.
        SupabaseTokenResponse verification = verifyOtp(
                request.email(),
                request.otp(),
                "recovery"
        );

        TokenResponse recoverySession = toTokenResponse(verification);

        // Chỉ sử dụng access token do bước verify recovery trả về.
        exchange(
                HttpMethod.PUT,
                "/user",
                Map.of("password", request.newPassword()),
                recoverySession.accessToken(),
                Void.class
        );
    }

    /*
     * Chỉ gọi khi chuẩn bị tạo profile mới.
     * GET /me và PATCH profile không cần gọi Supabase mỗi lần.
     */
    public SupabaseUserResponse requireVerifiedUser(Jwt jwt) {
        SupabaseUserResponse user = exchange(
                HttpMethod.GET,
                "/user",
                null,
                jwt.getTokenValue(),
                SupabaseUserResponse.class
        );

        if (!StringUtils.hasText(user.id())
                || !user.id().equals(jwt.getSubject())) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_IDENTITY",
                    "Authenticated identity is invalid"
            );
        }

        if (Boolean.TRUE.equals(user.anonymous())
                || !StringUtils.hasText(user.email())
                || user.emailConfirmedAt() == null) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "EMAIL_NOT_VERIFIED",
                    "A verified email address is required"
            );
        }

        return user;
    }

    private SupabaseTokenResponse verifyOtp(
            String email,
            String otp,
            String type
    ) {
        return exchange(
                HttpMethod.POST,
                "/verify",
                Map.of(
                        "email", email,
                        "token", otp,
                        "type", type
                ),
                null,
                SupabaseTokenResponse.class
        );
    }

    private TokenResponse toTokenResponse(
            SupabaseTokenResponse response
    ) {
        if (response == null
                || !StringUtils.hasText(response.accessToken())
                || !StringUtils.hasText(response.refreshToken())
                || !"bearer".equalsIgnoreCase(response.tokenType())
                || response.expiresIn() == null
                || response.expiresIn() <= 0) {
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "INVALID_AUTH_RESPONSE",
                    "Authentication provider returned an invalid session"
            );
        }

        return new TokenResponse(
                response.accessToken(),
                response.refreshToken(),
                response.tokenType(),
                response.expiresIn()
        );
    }

    private HttpHeaders createHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("apikey", supabaseProperties.key());

        if (StringUtils.hasText(accessToken)) {
            headers.setBearerAuth(accessToken);
        }

        return headers;
    }

    private <T> T exchange(
            HttpMethod method,
            String path,
            Object body,
            String accessToken,
            Class<T> responseType
    ) {
        String baseUrl = supabaseProperties.url()
                .replaceAll("/+$", "");

        String url = baseUrl + "/auth/v1" + path;

        HttpEntity<Object> entity = new HttpEntity<>(
                body,
                createHeaders(accessToken)
        );

        try {
            ResponseEntity<T> response = supabaseRestTemplate.exchange(
                    URI.create(url),
                    method,
                    entity,
                    responseType
            );

            T responseBody = response.getBody();

            if (responseType != Void.class && responseBody == null) {
                throw new ApiException(
                        HttpStatus.BAD_GATEWAY,
                        "INVALID_AUTH_RESPONSE",
                        "Authentication provider returned an empty response"
                );
            }

            return responseBody;
        } catch (RestClientResponseException ex) {
            throw translateProviderError(ex);
        } catch (ResourceAccessException ex) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUTH_PROVIDER_UNAVAILABLE",
                    "Authentication service is temporarily unavailable"
            );
        } catch (RestClientException ex) {
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "INVALID_AUTH_RESPONSE",
                    "Could not process authentication provider response"
            );
        }
    }

    private SupabaseAuthException translateProviderError(
            RestClientResponseException ex
    ) {
        String providerCode = readProviderCode(ex);
        int status = ex.getStatusCode().value();

        if (status >= 500 || "request_timeout".equals(providerCode)) {
            return providerError(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUTH_PROVIDER_UNAVAILABLE",
                    "Authentication service is temporarily unavailable",
                    providerCode
            );
        }

        if (status == 429) {
            return providerError(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AUTH_RATE_LIMITED",
                    "Too many authentication requests. Please try again later",
                    providerCode
            );
        }

        return switch (providerCode) {
            case "invalid_credentials", "user_not_found" -> providerError(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS",
                    "Email or password is incorrect",
                    providerCode
            );

            case "email_not_confirmed" -> providerError(
                    HttpStatus.FORBIDDEN,
                    "EMAIL_NOT_CONFIRMED",
                    "Please verify your email address",
                    providerCode
            );

            case "bad_jwt",
                 "session_not_found",
                 "session_expired",
                 "refresh_token_not_found",
                 "refresh_token_already_used" -> providerError(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_SESSION",
                    "Session is invalid or has expired",
                    providerCode
            );

            case "otp_expired" -> providerError(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_OTP",
                    "OTP is invalid or has expired",
                    providerCode
            );

            case "weak_password" -> providerError(
                    HttpStatus.BAD_REQUEST,
                    "WEAK_PASSWORD",
                    "Password does not meet the required policy",
                    providerCode
            );

            case "same_password" -> providerError(
                    HttpStatus.BAD_REQUEST,
                    "PASSWORD_UNCHANGED",
                    "New password must differ from the current password",
                    providerCode
            );

            case "user_already_exists", "email_exists" -> providerError(
                    HttpStatus.CONFLICT,
                    "ACCOUNT_ALREADY_EXISTS",
                    "Account already exists",
                    providerCode
            );

            case "user_banned" -> providerError(
                    HttpStatus.FORBIDDEN,
                    "ACCOUNT_DISABLED",
                    "Account cannot perform this operation",
                    providerCode
            );

            case "reauthentication_needed", "reauthentication_not_valid" -> providerError(
                    HttpStatus.UNAUTHORIZED,
                    "REAUTHENTICATION_REQUIRED",
                    "Please verify your identity again",
                    providerCode
            );

            case "signup_disabled",
                 "email_provider_disabled",
                 "email_address_not_authorized",
                 "provider_disabled" -> providerError(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUTH_CONFIGURATION_ERROR",
                    "Authentication operation is currently unavailable",
                    providerCode
            );

            default -> providerError(
                    status == 400 || status == 422
                            ? HttpStatus.BAD_REQUEST
                            : HttpStatus.BAD_GATEWAY,
                    "AUTH_REQUEST_FAILED",
                    "Authentication request could not be completed",
                    providerCode
            );
        };
    }

    private SupabaseAuthException providerError(
            HttpStatus status,
            String code,
            String message,
            String providerCode
    ) {
        return new SupabaseAuthException(
                status,
                code,
                message,
                providerCode
        );
    }

    private String readProviderCode(RestClientResponseException ex) {
        try {
            JsonNode json = objectMapper.readTree(
                    ex.getResponseBodyAsString()
            );

            if (json == null) {
                return "";
            }

            String errorCode = json.path("error_code").asText("");

            if (!errorCode.isBlank()) {
                return errorCode;
            }

            return json.path("code").asText("");
        } catch (Exception ignored) {
            // Có thể gateway trả HTML thay vì JSON.
            return "";
        }
    }
}
