package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.model.*;
import dev.sondank.projectbackend.model.enums.*;
import dev.sondank.projectbackend.repository.BookingRepository;
import dev.sondank.projectbackend.repository.TicketRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketLookupServiceTest {
    @Mock BookingRepository bookings;
    @Mock TicketRepository tickets;
    @Mock CurrentUserService currentUserService;
    @InjectMocks TicketLookupService service;
    Booking booking;
    AppUser owner;

    @BeforeEach void setup() {
        SecurityContextHolder.clearContext();
        owner = new AppUser();
        owner.setId(UUID.randomUUID());
        owner.setEmail("owner@example.com");
        owner.setPhone("0912345678");
        booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setBookingCode("BK-000001");
        booking.setUser(owner);
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER@example.com", "0912345678", "+84 912 345 678"})
    void guestUsesBookingOwnerContactForAllTickets(String contact) {
        when(bookings.findByBookingCode("BK-000001")).thenReturn(Optional.of(booking));
        when(tickets.findAllByBooking_IdOrderByCreatedAtAscIdAsc(booking.getId()))
                .thenReturn(List.of(ticket("TK-000001", VehicleType.TRAIN), ticket("TK-000002", VehicleType.BUS)));
        var result = service.lookup("bk-000001", contact);
        assertEquals(2, result.tickets().size());
        assertEquals("TRAIN", result.tickets().get(0).vehicleType());
        assertEquals("BUS", result.tickets().get(1).vehicleType());
        assertEquals(Instant.parse("2026-10-24T03:00:00Z"), result.tickets().get(0).departureAt());
        verifyNoInteractions(currentUserService);
    }

    @Test void ticketLookupReturnsOnlyRequestedTicket() {
        when(tickets.findByTicketCode("TK-000001")).thenReturn(Optional.of(ticket("TK-000001", VehicleType.BUS)));
        var result = service.lookup("TK-000001", owner.getEmail());
        assertEquals(1, result.tickets().size());
        assertEquals("TK-000001", result.tickets().get(0).ticketCode());
        assertEquals(booking.getBookingCode(), result.bookingCode());
        verifyNoInteractions(bookings);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "wrong@example.com", "passenger@example.com", "0900000000"})
    void passengerContactAndWrongContactCannotUnlockTicket(String contact) {
        when(tickets.findByTicketCode("TK-000001")).thenReturn(Optional.of(ticket("TK-000001", VehicleType.TRAIN)));
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.lookup("TK-000001", contact)).getStatusCode().value());
    }

    @Test void ownerCanLookupWithoutContact() {
        authenticate(owner);
        when(bookings.findByBookingCode(booking.getBookingCode())).thenReturn(Optional.of(booking));
        when(tickets.findAllByBooking_IdOrderByCreatedAtAscIdAsc(booking.getId())).thenReturn(List.of());
        assertTrue(service.lookup(booking.getBookingCode(), null).tickets().isEmpty());
    }

    @Test void anotherAccountCannotBypassOwnershipWithCorrectContact() {
        AppUser other = new AppUser();
        other.setId(UUID.randomUUID());
        other.setRole(AppUserRole.USER);
        authenticate(other);
        when(bookings.findByBookingCode(booking.getBookingCode())).thenReturn(Optional.of(booking));
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.lookup(booking.getBookingCode(), owner.getEmail())).getStatusCode().value());
        verifyNoInteractions(tickets);
    }

    @Test void missingCodeHasSameNotFoundResponse() {
        when(bookings.findByBookingCode("BK-999999")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.lookup("BK-999999", owner.getEmail())).getStatusCode().value());
    }

    private void authenticate(AppUser user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("actor", "unused", List.of()));
        when(currentUserService.requireActiveUser()).thenReturn(user);
    }

    private Ticket ticket(String code, VehicleType type) {
        Ticket ticket = new Ticket();
        ticket.setTicketCode(code);
        ticket.setBooking(booking);
        BookingPassenger passenger = new BookingPassenger();
        passenger.setFirstName("An"); passenger.setLastName("Nguyễn");
        passenger.setEmail("passenger@example.com");
        ticket.setPassenger(passenger);
        Vehicle vehicle = new Vehicle(); vehicle.setVehicleType(type); vehicle.setName("Vehicle");
        Trip trip = new Trip(); trip.setVehicle(vehicle); trip.setTripCode("TRIP-1"); ticket.setTrip(trip);
        Station station = new Station(); station.setName("Station");
        TripStop stop = new TripStop(); stop.setStation(station);
        stop.setDepartureAt(Instant.parse("2026-10-24T03:00:00Z"));
        ticket.setOriginStop(stop); ticket.setDestinationStop(stop);
        TripSeat seat = new TripSeat(); seat.setSeatType(SeatType.SEAT); ticket.setTripSeat(seat);
        ticket.setSeatLabel("A01"); ticket.setPriceAmount(BigDecimal.TEN); ticket.setStatus(TicketStatus.HELD);
        return ticket;
    }
}
