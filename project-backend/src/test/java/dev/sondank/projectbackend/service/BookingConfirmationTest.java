package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.mapper.BookingMapper;
import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.model.Ticket;
import dev.sondank.projectbackend.model.enums.BookingStatus;
import dev.sondank.projectbackend.model.enums.PaymentStatus;
import dev.sondank.projectbackend.model.enums.TicketStatus;
import dev.sondank.projectbackend.repository.BookingRepository;
import dev.sondank.projectbackend.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingConfirmationTest {
    @Mock private BookingRepository bookingRepository;
    @Mock private PaymentRepository paymentRepository;
    @Spy private BookingMapper bookingMapper = Mappers.getMapper(BookingMapper.class);
    @InjectMocks private BookingService bookingService;

    private Booking booking;
    private Payment payment;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setStatus(BookingStatus.PENDING);
        booking.setTotalAmount(new BigDecimal("250000.00"));
        booking.setExpiresAt(Instant.now().plusSeconds(900));

        ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setBooking(booking);
        ticket.setStatus(TicketStatus.HELD);
        ticket.setHeldUntil(booking.getExpiresAt());
        booking.getTickets().add(ticket);

        payment = new Payment();
        payment.setId(UUID.randomUUID());
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setAmount(new BigDecimal("250000"));

        when(bookingRepository.findByIdForUpdate(booking.getId()))
                .thenReturn(Optional.of(booking));
        when(paymentRepository.findById(payment.getId()))
                .thenReturn(Optional.of(payment));
    }

    @Test
    void confirmsBookingAndTicketsAndReturnsDetail() {
        var response = bookingService.confirmBookingAfterPayment(booking.getId(), payment.getId());

        assertEquals(BookingStatus.CONFIRMED, response.status());
        assertNotNull(response.confirmedAt());
        assertEquals(TicketStatus.CONFIRMED, ticket.getStatus());
        assertNull(ticket.getHeldUntil());
        assertEquals(booking.getConfirmedAt(), booking.getUpdatedAt());
        assertEquals(booking.getConfirmedAt(), ticket.getUpdatedAt());
        assertEquals(1, response.tickets().size());
        assertEquals(TicketStatus.CONFIRMED, response.tickets().getFirst().status());
    }

    @Test
    void repeatedConfirmationKeepsOriginalConfirmationTime() {
        bookingService.confirmBookingAfterPayment(booking.getId(), payment.getId());
        Instant confirmedAt = booking.getConfirmedAt();
        // A retry after the hold deadline must still return the confirmed booking.
        booking.setExpiresAt(Instant.now().minusSeconds(60));

        var response = bookingService.confirmBookingAfterPayment(booking.getId(), payment.getId());

        assertEquals(BookingStatus.CONFIRMED, response.status());
        assertEquals(confirmedAt, response.confirmedAt());
        assertEquals(confirmedAt, ticket.getUpdatedAt());
    }

    @Test
    void rejectsPaymentForAnotherBooking() {
        Booking otherBooking = new Booking();
        otherBooking.setId(UUID.randomUUID());
        payment.setBooking(otherBooking);
        assertConflict("Payment does not belong to this booking");
        assertUnchanged();
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"PENDING", "FAILED", "REFUNDED"})
    void rejectsUnsuccessfulPayment(PaymentStatus status) {
        payment.setStatus(status);
        assertConflict("Payment has not succeeded");
        assertUnchanged();
    }

    @Test
    void rejectsIncorrectAmount() {
        payment.setAmount(new BigDecimal("1.00"));
        assertConflict("Payment amount does not match booking total");
        assertUnchanged();
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = {"CANCELLED", "EXPIRED"})
    void rejectsTerminalBooking(BookingStatus status) {
        booking.setStatus(status);
        assertConflict("Only pending bookings can be confirmed");
        assertEquals(status, booking.getStatus());
        assertNull(booking.getConfirmedAt());
    }

    @Test
    void rejectsElapsedHoldWithoutChangingBookingOrTickets() {
        booking.setExpiresAt(Instant.now().minusSeconds(1));
        assertConflict("Booking has expired");
        assertUnchanged();
    }

    @Test
    void rejectsBookingWithoutTickets() {
        booking.getTickets().clear();
        assertConflict("Booking has no tickets");
        assertUnchanged();
    }

    @Test
    void rejectsReleasedTicketWithoutConfirmingBooking() {
        ticket.setStatus(TicketStatus.RELEASED);
        assertConflict("Pending booking contains tickets that are not held");
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertEquals(TicketStatus.RELEASED, ticket.getStatus());
        assertNull(booking.getConfirmedAt());
    }

    @Test
    void rejectsMissingPayment() {
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.empty());
        var exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.confirmBookingAfterPayment(booking.getId(), payment.getId()));
        assertEquals(404, exception.getStatusCode().value());
        assertUnchanged();
    }

    private void assertConflict(String reason) {
        var exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.confirmBookingAfterPayment(booking.getId(), payment.getId()));
        assertEquals(409, exception.getStatusCode().value());
        assertEquals(reason, exception.getReason());
    }

    private void assertUnchanged() {
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertNull(booking.getConfirmedAt());
        assertEquals(TicketStatus.HELD, ticket.getStatus());
        assertNotNull(ticket.getHeldUntil());
    }
}
