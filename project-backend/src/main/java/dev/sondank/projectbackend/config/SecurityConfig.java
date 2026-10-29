package dev.sondank.projectbackend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.sondank.projectbackend.dto.error.ApiErrorResponse;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import dev.sondank.projectbackend.repository.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {

        AuthenticationEntryPoint authenticationEntryPoint =
                (request, response, exception) -> {
                    response.setHeader(
                            HttpHeaders.WWW_AUTHENTICATE,
                            "Bearer"
                    );

                    writeError(
                            objectMapper,
                            request,
                            response,
                            HttpStatus.UNAUTHORIZED,
                            "UNAUTHORIZED",
                            "Access token is missing, invalid or expired"
                    );
                };

        AccessDeniedHandler accessDeniedHandler =
                (request, response, exception) -> writeError(
                        objectMapper,
                        request,
                        response,
                        HttpStatus.FORBIDDEN,
                        "ACCESS_DENIED",
                        "You do not have permission to access this resource"
                );

        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/tickets/lookup").permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/verify-email",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/logout",
                                "/api/v1/me/profile"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/me"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/me/profile"
                        ).authenticated()

                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/vehicles",
                                "/api/v1/vehicles/{id}",
                                "/api/v1/vehicles/{vehicleId}/sections",
                                "/api/v1/vehicle-sections/{id}",
                                "/api/v1/vehicle-sections/{sectionId}/seats",
                                "/api/v1/seats/{id}",
                                "/api/v1/stations",
                                "/api/v1/stations/{id}",
                                "/api/v1/routes",
                                "/api/v1/routes/{id}",
                                "/api/v1/trips",
                                "/api/v1/trips/{id}"
                        ).permitAll()

                        .requestMatchers(
                                "/api/v1/vehicles", "/api/v1/vehicles/**",
                                "/api/v1/vehicle-sections", "/api/v1/vehicle-sections/**",
                                "/api/v1/seats", "/api/v1/seats/**",
                                "/api/v1/stations", "/api/v1/stations/**",
                                "/api/v1/routes", "/api/v1/routes/**",
                                "/api/v1/trips", "/api/v1/trips/**",
                                "/api/v1/app-users", "/api/v1/app-users/**",
                                "/api/v1/bookings", "/api/v1/bookings/**",
                                "/api/v1/payments", "/api/v1/payments/**",
                                "/api/v1/tickets", "/api/v1/tickets/**"
                        ).authenticated()


                        .anyRequest().denyAll()
                )

                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                jwtAuthenticationConverter
                        ))
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                );

        return http.build();
    }

    private void writeError(
            ObjectMapper objectMapper,
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String code,
            String message
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiErrorResponse body = new ApiErrorResponse(
                status.value(),
                code,
                message,
                request.getRequestURI(),
                List.of()
        );

        objectMapper.writeValue(response.getWriter(), body);
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter(
            AppUserRepository appUserRepository
    ) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String subject = jwt.getSubject();

            if (subject == null || subject.isBlank()) {
                return List.of();
            }

            return appUserRepository.findByExternalSubject(subject)
                    .filter(user ->
                            user.getStatus() == AppUserStatus.ACTIVE)
                    .map(user -> List.<GrantedAuthority>of(
                            new SimpleGrantedAuthority(
                                    "ROLE_" + user.getRole().name()
                            )
                    ))
                    .orElseGet(List::of);
        });

        return converter;
    }
}
