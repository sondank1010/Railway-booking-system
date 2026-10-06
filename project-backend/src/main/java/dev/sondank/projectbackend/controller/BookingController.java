package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.booking.BookingCreateRequest;
import dev.sondank.projectbackend.dto.booking.BookingDetailResponse;
import dev.sondank.projectbackend.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bookings")
public class BookingController {
    private final BookingService bookingService;

    @PostMapping("/create")
    public ResponseEntity<BookingDetailResponse> createBooking(
            @RequestHeader("X-User-Id") UUID actorUserId,
            @Valid @RequestBody BookingCreateRequest request
    ) {
        BookingDetailResponse response =
                bookingService.createBooking(actorUserId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

}
