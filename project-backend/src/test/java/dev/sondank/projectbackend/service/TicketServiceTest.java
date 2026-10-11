package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.booking.TicketDetail;
import dev.sondank.projectbackend.mapper.BookingMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.Ticket;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
    @Mock private TicketRepository ticketRepository;
    @Mock private AppUserService appUserService;
    @Spy private BookingMapper bookingMapper = Mappers.getMapper(BookingMapper.class);
    @InjectMocks private TicketService ticketService;

    private AppUser actor;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        actor = new AppUser();
        actor.setId(UUID.randomUUID());
        actor.setRole(AppUserRole.USER);
        Booking booking = new Booking();
        booking.setUser(actor);
        ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setTicketCode("TK-000001");
        ticket.setBooking(booking);
        when(appUserService.requireActiveUser(actor.getId())).thenReturn(actor);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void ownerCanReadTicket(boolean byCode) {
        stubTicket(byCode, Optional.of(ticket));
        TicketDetail detail = readTicket(byCode);
        assertEquals(ticket.getId(), detail.id());
        assertEquals(ticket.getTicketCode(), detail.ticketCode());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void adminCanReadAnotherUsersTicket(boolean byCode) {
        setDifferentOwner();
        actor.setRole(AppUserRole.ADMIN);
        stubTicket(byCode, Optional.of(ticket));
        assertEquals(ticket.getId(), readTicket(byCode).id());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void otherUserCannotReadTicket(boolean byCode) {
        setDifferentOwner();
        stubTicket(byCode, Optional.of(ticket));
        var exception = assertThrows(ResponseStatusException.class, () -> readTicket(byCode));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(bookingMapper);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void missingTicketReturnsNotFound(boolean byCode) {
        stubTicket(byCode, Optional.empty());
        var exception = assertThrows(ResponseStatusException.class, () -> readTicket(byCode));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @ParameterizedTest
    @EnumSource(AppUserRole.class)
    void myTicketsUsesOnlyActorsBookingOwnership(AppUserRole role) {
        actor.setRole(role);
        when(ticketRepository.findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(actor.getId()))
                .thenReturn(List.of(ticket));
        var details = ticketService.getMyTickets(actor.getId());
        assertEquals(List.of(ticket.getId()), details.stream().map(TicketDetail::id).toList());
        assertEquals(ticket.getTicketCode(), details.getFirst().ticketCode());
        verify(ticketRepository).findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(actor.getId());
        verifyNoMoreInteractions(ticketRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void inactiveUserCannotQueryTickets(int operation) {
        when(appUserService.requireActiveUser(actor.getId()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not active"));
        var exception = assertThrows(ResponseStatusException.class, () -> {
            if (operation == 2) {
                ticketService.getMyTickets(actor.getId());
            } else {
                readTicket(operation == 1);
            }
        });
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(ticketRepository, bookingMapper);
    }

    @ParameterizedTest
    @EnumSource(AppUserRole.class)
    void noTicketsReturnsEmptyList(AppUserRole role) {
        actor.setRole(role);
        when(ticketRepository.findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(actor.getId()))
                .thenReturn(List.of());
        assertTrue(ticketService.getMyTickets(actor.getId()).isEmpty());
    }

    private void setDifferentOwner() {
        AppUser owner = new AppUser();
        owner.setId(UUID.randomUUID());
        ticket.getBooking().setUser(owner);
    }

    private void stubTicket(boolean byCode, Optional<Ticket> result) {
        if (byCode) {
            when(ticketRepository.findByTicketCode(ticket.getTicketCode())).thenReturn(result);
        } else {
            when(ticketRepository.findById(ticket.getId())).thenReturn(result);
        }
    }

    private TicketDetail readTicket(boolean byCode) {
        return byCode
                ? ticketService.getTicketDetailByCode(ticket.getTicketCode(), actor.getId())
                : ticketService.getTicketDetailById(ticket.getId(), actor.getId());
    }
}
