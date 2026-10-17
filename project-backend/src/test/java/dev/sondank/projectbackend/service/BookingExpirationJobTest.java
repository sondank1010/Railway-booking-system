package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.model.enums.BookingStatus;
import dev.sondank.projectbackend.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingExpirationJobTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private BookingExpirationJob job;

    @Test
    void processesEveryDueBooking() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        when(bookingRepository.findDueBookingIds(
                eq(BookingStatus.PENDING),
                any(Instant.class)
        )).thenReturn(List.of(firstId, secondId));

        when(bookingService.expireBookingIfDue(firstId))
                .thenReturn(true);

        // Có thể booking đã được xác nhận bởi request khác
        // sau lúc job lấy danh sách ID.
        when(bookingService.expireBookingIfDue(secondId))
                .thenReturn(false);

        job.expireBookings();

        verify(bookingService).expireBookingIfDue(firstId);
        verify(bookingService).expireBookingIfDue(secondId);
        verifyNoMoreInteractions(bookingService);
    }

    @Test
    void continuesWhenOneBookingFails() {
        UUID failedId = UUID.randomUUID();
        UUID nextId = UUID.randomUUID();

        when(bookingRepository.findDueBookingIds(
                eq(BookingStatus.PENDING),
                any(Instant.class)
        )).thenReturn(List.of(failedId, nextId));

        when(bookingService.expireBookingIfDue(failedId))
                .thenThrow(new IllegalStateException("Test failure"));

        when(bookingService.expireBookingIfDue(nextId))
                .thenReturn(true);

        assertDoesNotThrow(job::expireBookings);

        verify(bookingService).expireBookingIfDue(failedId);
        verify(bookingService).expireBookingIfDue(nextId);
    }

    @Test
    void doesNothingWhenThereAreNoDueBookings() {
        when(bookingRepository.findDueBookingIds(
                eq(BookingStatus.PENDING),
                any(Instant.class)
        )).thenReturn(List.of());

        job.expireBookings();

        verifyNoInteractions(bookingService);
    }
}