package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.booking.BookingShortResponse;
import dev.sondank.projectbackend.exception.GlobalExceptionHandler;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.model.enums.AppUserStatus;
import dev.sondank.projectbackend.repository.AppUserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;
import dev.sondank.projectbackend.model.enums.BookingStatus;
import dev.sondank.projectbackend.repository.BookingRepository;
import dev.sondank.projectbackend.service.CurrentUserService;
import dev.sondank.projectbackend.service.BookingService;
import dev.sondank.projectbackend.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class MyBookingsTest {
    @Mock private CurrentUserService currentUserService;
    @Mock private BookingRepository bookingRepository;
    @InjectMocks private BookingService bookingService;
    @InjectMocks private PaymentService paymentService;
    private MockMvc mvc;
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new BookingController(bookingService, paymentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @ParameterizedTest
    @EnumSource(AppUserRole.class)
    void returnsOnlyActorQueryResultsForUsersAndAdmins(AppUserRole role) throws Exception {
        AppUser actor = new AppUser();
        actor.setId(userId);
        actor.setRole(role);
        when(currentUserService.requireActiveUser()).thenReturn(actor);
        UUID bookingId = UUID.randomUUID();
        when(bookingRepository.findShortResponsesByUserId(userId)).thenReturn(List.of(
                new BookingShortResponse(bookingId, "BK123", userId, BookingStatus.PENDING,
                        new BigDecimal("500000.00"), null, null, Instant.now(), null)
        ));

        mvc.perform(get("/api/v1/bookings/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(bookingId.toString()))
                .andExpect(jsonPath("$[0].userId").value(userId.toString()))
                .andExpect(jsonPath("$[0].bookingCode").value("BK123"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].passengers").doesNotExist())
                .andExpect(jsonPath("$[0].tickets").doesNotExist());

        verify(bookingRepository).findShortResponsesByUserId(userId);
        verifyNoMoreInteractions(bookingRepository);
    }

    @Test
    void returnsEmptyArrayWhenActorHasNoBookings() throws Exception {
        AppUser actor = new AppUser();
        actor.setId(userId);
        when(currentUserService.requireActiveUser()).thenReturn(actor);
        when(bookingRepository.findShortResponsesByUserId(userId)).thenReturn(List.of());

        mvc.perform(get("/api/v1/bookings/me"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"FORBIDDEN", "NOT_FOUND"})
    void rejectsInvalidActorBeforeQueryingBookings(HttpStatus status) throws Exception {
        when(currentUserService.requireActiveUser())
                .thenThrow(new ResponseStatusException(status, "User unavailable"));

        mvc.perform(get("/api/v1/bookings/me"))
                .andExpect(status().is(status.value()));

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void jwtSubjectDeterminesActorEvenWithAnotherUsersHeader() throws Exception {
        AppUserRepository users = mock(AppUserRepository.class);
        ReflectionTestUtils.setField(bookingService, "currentUserService", new CurrentUserService(users));
        AppUser actor = new AppUser();
        actor.setId(userId);
        actor.setStatus(AppUserStatus.ACTIVE);
        String subject = "authenticated-subject";
        when(users.findByExternalSubject(subject)).thenReturn(Optional.of(actor));
        when(bookingRepository.findShortResponsesByUserId(userId)).thenReturn(List.of());
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256").subject(subject).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        try {
            mvc.perform(get("/api/v1/bookings/me")
                            .header("X-User-Id", UUID.randomUUID()))
                    .andExpect(status().isOk());
            verify(users).findByExternalSubject(subject);
            verify(bookingRepository).findShortResponsesByUserId(userId);
            verifyNoMoreInteractions(bookingRepository);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void rejectsUnauthenticatedActorWithoutQueryingBookings() throws Exception {
        when(currentUserService.requireActiveUser())
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        mvc.perform(get("/api/v1/bookings/me"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(bookingRepository);
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            "invalid", "00000000-0000-0000-0000-000000000001"
    })
    void ignoresClientSuppliedUserId(String suppliedId) throws Exception {
        AppUser actor = new AppUser();
        actor.setId(userId);
        when(currentUserService.requireActiveUser()).thenReturn(actor);
        when(bookingRepository.findShortResponsesByUserId(userId)).thenReturn(List.of());

        mvc.perform(get("/api/v1/bookings/me").header("X-User-Id", suppliedId))
                .andExpect(status().isOk());
        verify(bookingRepository).findShortResponsesByUserId(userId);
        verifyNoMoreInteractions(bookingRepository);
    }
}
