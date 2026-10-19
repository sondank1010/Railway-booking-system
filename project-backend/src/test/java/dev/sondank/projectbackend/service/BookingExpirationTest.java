package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.model.enums.PaymentStatus;
import dev.sondank.projectbackend.repository.PaymentRepository;
import java.util.List;
import dev.sondank.projectbackend.model.Ticket;
import dev.sondank.projectbackend.model.enums.BookingStatus;
import dev.sondank.projectbackend.model.enums.TicketStatus;
import dev.sondank.projectbackend.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingExpirationTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private BookingService bookingService;

    private Booking booking;

    @BeforeEach
    void setUp() {
        booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setStatus(BookingStatus.PENDING);

        // Mặc định: đã hết hạn một phút.
        Instant now = Instant.now();

        booking.setExpiresAt(now.minusSeconds(60));
        booking.setUpdatedAt(now.minusSeconds(120));

        // Hai vé để kiểm tra service giải phóng tất cả vé.
        for (int i = 0; i < 2; i++) {
            Ticket ticket = new Ticket();
            ticket.setId(UUID.randomUUID());
            ticket.setBooking(booking);
            ticket.setStatus(TicketStatus.HELD);
            ticket.setHeldUntil(booking.getExpiresAt());
            ticket.setUpdatedAt(booking.getUpdatedAt());

            booking.getTickets().add(ticket);
        }

        when(bookingRepository.findByIdForUpdate(booking.getId()))
                .thenReturn(Optional.of(booking));
    }

    @Test
    void expirationFailsPendingPaymentsAndPreservesExistingFailures() {
        Payment pending = new Payment();
        pending.setStatus(PaymentStatus.PENDING);
        Payment failed = new Payment();
        failed.setStatus(PaymentStatus.FAILED);
        failed.setFailureReason("CANCELLED_BY_USER");
        when(paymentRepository.findAllPaymentsByBookingId(booking.getId()))
                .thenReturn(List.of(pending, failed));

        assertTrue(bookingService.expireBookingIfDue(booking.getId()));
        assertEquals(PaymentStatus.FAILED, pending.getStatus());
        assertEquals("BOOKING_EXPIRED", pending.getFailureReason());
        assertEquals(booking.getUpdatedAt(), pending.getUpdatedAt());
        assertEquals("CANCELLED_BY_USER", failed.getFailureReason());
    }

    @Test
    void expiresDueBookingAndReleasesAllTickets() {
        Instant previousUpdatedAt = booking.getUpdatedAt();

        boolean result =
                bookingService.expireBookingIfDue(booking.getId());

        assertTrue(result);
        assertEquals(BookingStatus.EXPIRED, booking.getStatus());

        assertNotNull(booking.getUpdatedAt());
        assertTrue(booking.getUpdatedAt().isAfter(previousUpdatedAt));

        for (Ticket ticket : booking.getTickets()) {
            assertEquals(TicketStatus.RELEASED, ticket.getStatus());
            assertNull(ticket.getHeldUntil());

            assertEquals(
                    booking.getUpdatedAt(),
                    ticket.getUpdatedAt()
            );
        }

        verify(bookingRepository)
                .findByIdForUpdate(booking.getId());
    }

    @Test
    void doesNotExpireBookingBeforeDeadline() {
        Instant futureDeadline = Instant.now().plusSeconds(900);

        booking.setExpiresAt(futureDeadline);
        booking.getTickets().forEach(
                ticket -> ticket.setHeldUntil(futureDeadline)
        );

        Instant previousUpdatedAt = booking.getUpdatedAt();

        boolean result =
                bookingService.expireBookingIfDue(booking.getId());

        assertFalse(result);
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertEquals(previousUpdatedAt, booking.getUpdatedAt());

        for (Ticket ticket : booking.getTickets()) {
            assertEquals(TicketStatus.HELD, ticket.getStatus());
            assertEquals(futureDeadline, ticket.getHeldUntil());
            assertEquals(previousUpdatedAt, ticket.getUpdatedAt());
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = BookingStatus.class,
            names = {"CONFIRMED", "CANCELLED", "EXPIRED"}
    )
    void ignoresBookingsThatAreNotPending(BookingStatus status) {
        booking.setStatus(status);

        TicketStatus ticketStatus =
                status == BookingStatus.CONFIRMED
                        ? TicketStatus.CONFIRMED
                        : TicketStatus.RELEASED;

        booking.getTickets().forEach(ticket -> {
            ticket.setStatus(ticketStatus);
            ticket.setHeldUntil(null);
        });

        Instant previousUpdatedAt = booking.getUpdatedAt();

        boolean result =
                bookingService.expireBookingIfDue(booking.getId());

        assertFalse(result);
        assertEquals(status, booking.getStatus());
        assertEquals(previousUpdatedAt, booking.getUpdatedAt());

        for (Ticket ticket : booking.getTickets()) {
            assertEquals(ticketStatus, ticket.getStatus());
            assertNull(ticket.getHeldUntil());
            assertEquals(previousUpdatedAt, ticket.getUpdatedAt());
        }
    }

    @Test
    void repeatedExpirationDoesNotChangeResultingState() {
        assertTrue(
                bookingService.expireBookingIfDue(booking.getId())
        );

        Instant expiredAt = booking.getUpdatedAt();

        assertFalse(
                bookingService.expireBookingIfDue(booking.getId())
        );

        assertEquals(BookingStatus.EXPIRED, booking.getStatus());
        assertEquals(expiredAt, booking.getUpdatedAt());

        for (Ticket ticket : booking.getTickets()) {
            assertEquals(TicketStatus.RELEASED, ticket.getStatus());
            assertNull(ticket.getHeldUntil());
            assertEquals(expiredAt, ticket.getUpdatedAt());
        }
    }

    @Test
    void rejectsPendingBookingWithoutExpirationTime() {
        booking.setExpiresAt(null);
        Instant previousUpdatedAt = booking.getUpdatedAt();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.expireBookingIfDue(
                        booking.getId()
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(
                "Pending booking has no expiration time",
                exception.getReason()
        );

        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertEquals(previousUpdatedAt, booking.getUpdatedAt());

        for (Ticket ticket : booking.getTickets()) {
            assertEquals(TicketStatus.HELD, ticket.getStatus());
            assertNotNull(ticket.getHeldUntil());
            assertEquals(previousUpdatedAt, ticket.getUpdatedAt());
        }
    }

    @Test
    void rejectsBookingWithoutTickets() {
        booking.getTickets().clear();
        Instant previousUpdatedAt = booking.getUpdatedAt();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.expireBookingIfDue(
                        booking.getId()
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals("Booking has no tickets", exception.getReason());

        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertEquals(previousUpdatedAt, booking.getUpdatedAt());
    }

    @Test
    void rejectsInvalidTicketsBeforeChangingAnyTicket() {
        // Vé đầu vẫn HELD, vé thứ hai đã CONFIRMED.
        booking.getTickets().get(1)
                .setStatus(TicketStatus.CONFIRMED);
        booking.getTickets().get(1).setHeldUntil(null);

        Instant previousUpdatedAt = booking.getUpdatedAt();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.expireBookingIfDue(
                        booking.getId()
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(
                "Pending booking contains tickets that are not held",
                exception.getReason()
        );

        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertEquals(previousUpdatedAt, booking.getUpdatedAt());

        Ticket firstTicket = booking.getTickets().getFirst();
        assertEquals(TicketStatus.HELD, firstTicket.getStatus());
        assertNotNull(firstTicket.getHeldUntil());

        Ticket secondTicket = booking.getTickets().get(1);
        assertEquals(TicketStatus.CONFIRMED, secondTicket.getStatus());
        assertNull(secondTicket.getHeldUntil());

        for (Ticket ticket : booking.getTickets()) {
            assertEquals(previousUpdatedAt, ticket.getUpdatedAt());
        }
    }

    @Test
    void rejectsMissingBooking() {
        when(bookingRepository.findByIdForUpdate(booking.getId()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.expireBookingIfDue(
                        booking.getId()
                )
        );

        assertEquals(404, exception.getStatusCode().value());
        assertEquals("Booking not found", exception.getReason());
    }
}
