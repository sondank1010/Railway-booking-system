package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.mapper.PaymentMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.repository.BookingRepository;
import dev.sondank.projectbackend.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentAccessTest {
    @Mock private CurrentUserService currentUserService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private PaymentMapper paymentMapper;
    @InjectMocks private PaymentService paymentService;

    private AppUser actor;
    private Booking booking;
    private Payment payment;

    @BeforeEach
    void setUp() {
        actor = new AppUser();
        actor.setId(UUID.randomUUID());
        actor.setRole(AppUserRole.USER);
        booking = new Booking();
        booking.setId(UUID.randomUUID());
        booking.setUser(actor);
        payment = new Payment();
        payment.setId(UUID.randomUUID());
        payment.setBooking(booking);
        when(currentUserService.requireActiveUser()).thenReturn(actor);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void ownerCanReadPayments(boolean list) {
        stubResource(list);
        if (list) {
            when(paymentRepository.findAllPaymentsByBookingId(booking.getId()))
                    .thenReturn(List.of(payment));
        }
        read(list);
        verify(paymentMapper).toPaymentResponse(payment);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void adminCanReadAnotherOwnersPayments(boolean list) {
        differentOwner();
        actor.setRole(AppUserRole.ADMIN);
        stubResource(list);
        if (list) {
            when(paymentRepository.findAllPaymentsByBookingId(booking.getId()))
                    .thenReturn(List.of(payment));
        }
        read(list);
        verify(paymentMapper).toPaymentResponse(payment);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void anotherUserCannotReadPayments(boolean list) {
        differentOwner();
        stubResource(list);
        var exception = assertThrows(ResponseStatusException.class, () -> read(list));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(paymentMapper);
        verify(paymentRepository, never()).findAllPaymentsByBookingId(any());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void unavailableActorCannotQueryPayments(boolean list) {
        when(currentUserService.requireActiveUser())
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));
        assertThrows(ResponseStatusException.class, () -> read(list));
        verifyNoInteractions(paymentRepository, bookingRepository, paymentMapper);
    }

    private void differentOwner() {
        AppUser owner = new AppUser();
        owner.setId(UUID.randomUUID());
        booking.setUser(owner);
    }

    private void stubResource(boolean list) {
        if (list) {
            when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
        } else {
            when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));
        }
    }

    private void read(boolean list) {
        if (list) {
            paymentService.findAllPaymentByBookingId(booking.getId());
        } else {
            paymentService.findByPaymentId(payment.getId());
        }
    }
}
