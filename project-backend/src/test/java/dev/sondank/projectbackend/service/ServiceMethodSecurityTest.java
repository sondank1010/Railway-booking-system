package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.auth.AuthService;
import dev.sondank.projectbackend.exception.ApiException;
import dev.sondank.projectbackend.mapper.AppUserMapper;
import dev.sondank.projectbackend.mapper.BookingMapper;
import dev.sondank.projectbackend.mapper.VehicleMapper;
import dev.sondank.projectbackend.mapper.VehicleSectionMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.repository.AppUserRepository;
import dev.sondank.projectbackend.repository.TicketRepository;
import dev.sondank.projectbackend.repository.VehicleRepository;
import dev.sondank.projectbackend.repository.VehicleSectionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServiceMethodSecurityTest {
    private AnnotationConfigApplicationContext context;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        context = new AnnotationConfigApplicationContext(TestConfig.class);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        context.close();
    }

    @Test
    void publicVehicleReadWorksWithoutAuthentication() {
        UUID id = UUID.randomUUID();
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> context.getBean(VehicleService.class).getVehicleById(id));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(context.getBean(VehicleRepository.class)).findById(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "ANONYMOUS"})
    void nonAdminCannotExecuteVehicleMutation(String role) {
        authenticate(role);
        assertThrows(AccessDeniedException.class,
                () -> context.getBean(VehicleService.class).deleteVehicleById(UUID.randomUUID()));
        verifyNoInteractions(context.getBean(VehicleRepository.class));
    }

    @Test
    void adminCanEnterVehicleMutation() {
        authenticate("ADMIN");
        UUID id = UUID.randomUUID();
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> context.getBean(VehicleService.class).deleteVehicleById(id));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(context.getBean(VehicleRepository.class)).findById(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "ADMIN"})
    void bothRolesCanReadTheirOwnTicketList(String role) {
        authenticate(role);
        AppUser actor = new AppUser();
        actor.setId(UUID.randomUUID());
        when(context.getBean(CurrentUserService.class).requireActiveUser()).thenReturn(actor);

        assertTrue(context.getBean(TicketService.class).getMyTickets().isEmpty());
        verify(context.getBean(TicketRepository.class))
                .findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(actor.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"NONE", "ANONYMOUS"})
    void missingApplicationRoleCannotEnterTicketService(String role) {
        authenticate(role);
        assertThrows(AccessDeniedException.class,
                () -> context.getBean(TicketService.class).getMyTickets());
        verifyNoInteractions(context.getBean(CurrentUserService.class),
                context.getBean(TicketRepository.class));
    }

    @Test
    void authenticatedIdentityWithoutProfileCanEnterProfileCreation() {
        authenticate("NONE");
        // Stop at identity verification: reaching it proves the bootstrap method
        // does not require an application role or an existing profile.
        ApiException marker = new ApiException(HttpStatus.BAD_REQUEST, "TEST", "Stop here");
        when(context.getBean(AuthService.class).requireVerifiedUser(any())).thenThrow(marker);

        ApiException error = assertThrows(ApiException.class,
                () -> context.getBean(MeService.class).createProfile(jwt(), null));
        assertSame(marker, error);
        verify(context.getBean(AppUserRepository.class)).findByExternalSubject("test-subject");
    }

    @Test
    void anonymousCannotCreateProfile() {
        authenticate("ANONYMOUS");
        assertThrows(AccessDeniedException.class,
                () -> context.getBean(MeService.class).createProfile(jwt(), null));
        verifyNoInteractions(context.getBean(AppUserRepository.class),
                context.getBean(AuthService.class));
    }

    private static Jwt jwt() {
        return Jwt.withTokenValue("test-token").header("alg", "RS256")
                .subject("test-subject").build();
    }

    private static void authenticate(String role) {
        if (role.equals("ANONYMOUS")) {
            SecurityContextHolder.getContext().setAuthentication(
                    new AnonymousAuthenticationToken("test", "anonymousUser",
                            List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        } else {
            var authorities = role.equals("NONE")
                    ? List.<SimpleGrantedAuthority>of()
                    : List.of(new SimpleGrantedAuthority("ROLE_" + role));
            SecurityContextHolder.getContext().setAuthentication(
                    new JwtAuthenticationToken(jwt(), authorities));
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class TestConfig {
        @Bean VehicleRepository vehicles() { return mock(VehicleRepository.class); }
        @Bean TicketRepository tickets() { return mock(TicketRepository.class); }
        @Bean AppUserRepository users() { return mock(AppUserRepository.class); }
        @Bean CurrentUserService currentUser() { return mock(CurrentUserService.class); }
        @Bean AuthService auth() { return mock(AuthService.class); }

        @Bean
        VehicleService vehicleService(VehicleRepository repository) {
            return new VehicleService(repository, mock(VehicleMapper.class),
                    mock(VehicleSectionRepository.class), mock(VehicleSectionMapper.class));
        }

        @Bean
        TicketService ticketService(TicketRepository repository, CurrentUserService currentUser) {
            return new TicketService(repository, currentUser, mock(BookingMapper.class));
        }

        @Bean
        MeService meService( AppUserRepository repository, AuthService auth) {
            return new MeService(repository, mock(AppUserMapper.class), auth);
        }
    }
}
