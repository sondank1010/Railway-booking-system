package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.booking.BookingCreateRequest;
import dev.sondank.projectbackend.dto.booking.BookingDetailResponse;
import dev.sondank.projectbackend.dto.booking.BookingShortResponse;
import dev.sondank.projectbackend.dto.payment.PaymentCreateRequest;
import dev.sondank.projectbackend.dto.payment.PaymentResponse;
import dev.sondank.projectbackend.service.BookingService;
import dev.sondank.projectbackend.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bookings")
public class BookingController {
    private final BookingService bookingService;
    private final PaymentService paymentService;

    @PostMapping("/create")
    public ResponseEntity<BookingDetailResponse> createBooking(
            @Valid @RequestBody BookingCreateRequest request
    ) {
        BookingDetailResponse response =
                bookingService.createBooking(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<List<BookingShortResponse>> getMyBookings() {
        return ResponseEntity.ok(bookingService.getMyBookings());
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingDetailResponse> getBookingDetail(
            @PathVariable UUID bookingId
    ) {
        BookingDetailResponse response =
                bookingService.getBookingDetailById(bookingId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingDetailResponse> cancelBooking(
            @PathVariable UUID bookingId
    ) {
        return ResponseEntity.ok(
                bookingService.cancelBooking(bookingId)
        );
    }

    @GetMapping("/{bookingId}/payments")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(@PathVariable UUID bookingId){
        return ResponseEntity.ok(paymentService.findAllPaymentByBookingId(bookingId));
    }

    @PostMapping("/{bookingId}/payments")
    public ResponseEntity<PaymentResponse> createPayment(
            @PathVariable UUID bookingId,
            @Valid @RequestBody PaymentCreateRequest request
    ) {
        PaymentResponse response = paymentService.createPayment(
                bookingId, request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

}
