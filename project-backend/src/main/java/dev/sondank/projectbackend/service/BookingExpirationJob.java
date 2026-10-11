package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.model.enums.BookingStatus;
import dev.sondank.projectbackend.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "jobs.booking-expiration.enabled",
        havingValue = "true"
)
public class BookingExpirationJob {

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;

    @Scheduled(
            initialDelay = 10000,
            fixedDelay = 30000
    )
    public void expireBookings() {
        List<UUID> bookingIds = bookingRepository.findDueBookingIds(
                BookingStatus.PENDING,
                Instant.now()
        );

        for (UUID bookingId : bookingIds) {
            try {
                if (bookingService.expireBookingIfDue(bookingId)) {
                    log.info("Expired booking {}", bookingId);
                }
            } catch (Exception exception) {
                log.error(
                        "Failed to expire booking {}",
                        bookingId,
                        exception
                );
            }
        }
    }
}