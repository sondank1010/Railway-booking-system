package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.payment.PaymentCreateRequest;
import dev.sondank.projectbackend.mapper.PaymentMapper;
import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.model.Payment;
import dev.sondank.projectbackend.dto.payment.PaymentResponse;
import dev.sondank.projectbackend.model.enums.BookingStatus;
import dev.sondank.projectbackend.model.enums.PaymentStatus;
import dev.sondank.projectbackend.repository.BookingRepository;
import dev.sondank.projectbackend.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service

public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final PaymentMapper paymentMapper;
    private final CurrentUserService currentUserService;
    private final BookingService bookingService;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public PaymentResponse findByPaymentId(UUID paymentId) {
        AppUser actor = currentUserService.requireActiveUser();
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        requirePaymentReadAccess(payment.getBooking(), actor);
        return paymentMapper.toPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public List<PaymentResponse> findAllPaymentByBookingId(UUID bookingId) {
        AppUser actor = currentUserService.requireActiveUser();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Booking not found"
                ));
        requirePaymentReadAccess(booking, actor);

        List<Payment> payments =
                paymentRepository.findAllPaymentsByBookingId(bookingId);

        List<PaymentResponse> responses = new ArrayList<>();
        for (Payment payment : payments) {
            responses.add(paymentMapper.toPaymentResponse(payment));
        }

        return responses;
    }

    private void requirePaymentReadAccess(Booking booking, AppUser actor) {
        boolean isOwner = booking.getUser().getId().equals(actor.getId());
        boolean isAdmin = actor.getRole() == AppUserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the booking owner or an admin can view payments"
            );
        }
    }

    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public PaymentResponse createPayment(
            UUID bookingId,
            PaymentCreateRequest request
    ) {
        AppUser actor = currentUserService.requireActiveUser();

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found"
                ));

        if (!booking.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own this booking"
            );
        }

        Instant now = Instant.now();

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending bookings can be paid"
            );
        }

        if (booking.getExpiresAt() == null
                || !now.isBefore(booking.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has expired or has no expiration time"
            );
        }

        BigDecimal expectedAmount = getExpectedAmount(request, booking);

        //Mock
        if (!"MOCK".equals(request.provider())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment provider"
            );
        }

        if (paymentRepository.existsByBooking_IdAndStatus(
                bookingId, PaymentStatus.SUCCEEDED)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking already has a successful payment"
            );
        }

        if (paymentRepository.existsByBooking_IdAndStatus(
                bookingId, PaymentStatus.PENDING)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking already has a pending payment"
            );
        }

        Payment payment = new Payment();
        payment.setBooking(booking);
//        payment.setProvider(request.provider());
        payment.setProvider("MOCK");

        // Luôn lấy số tiền chuẩn từ booking.
        payment.setAmount(expectedAmount);

        payment.setStatus(PaymentStatus.PENDING);
        payment.setPaidAt(null);
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        payment.setIdempotencyKey(UUID.randomUUID().toString());
        Payment saved = paymentRepository.save(payment);

        return paymentMapper.toPaymentResponse(saved);
    }

    private static @NonNull BigDecimal getExpectedAmount(PaymentCreateRequest request, Booking booking) {
        BigDecimal expectedAmount = booking.getTotalAmount();

        if (expectedAmount == null || expectedAmount.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has an invalid total amount"
            );
        }

        if (request.amount().compareTo(expectedAmount) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount does not match booking total"
            );
        }
        return expectedAmount;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public PaymentResponse completeMockPayment(
            UUID paymentId
    ) {
        AppUser actor = currentUserService.requireActiveUser();

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        UUID bookingId = payment.getBooking().getId();

        // Dùng cùng khóa booking với create/cancel/expire.
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found"
                ));

        if (!booking.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own this booking"
            );
        }

        if (!"MOCK".equals(payment.getProvider())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only mock payments can use this endpoint"
            );
        }

        // Request trước đã hoàn tất: trả lại kết quả, không thanh toán lại.
        // Dùng trạng thái booking vừa đọc dưới khóa để xử lý request đồng thời.
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            // Payment có thể đã được tải trước lúc chờ khóa.
            // Đọc lại trạng thái mới nhất bằng refresh.
            entityManager.refresh(payment);

            if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
                return paymentMapper.toPaymentResponse(payment);
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking was confirmed by another payment"
            );
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending bookings can be paid"
            );
        }

        Instant now = Instant.now();

        if (booking.getExpiresAt() == null
                || !now.isBefore(booking.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has expired or has no expiration time"
            );
        }

        // Đồng bộ lại payment sau khi đã lấy khóa booking.
        entityManager.refresh(payment);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending payments can be completed"
            );
        }

        if (paymentRepository.existsByBooking_IdAndStatus(
                bookingId, PaymentStatus.SUCCEEDED)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking already has a successful payment"
            );
        }

        // MOCK: giả lập thanh toán thành công ngay.
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setPaidAt(now);
        payment.setUpdatedAt(now);

        // Hàm hiện có kiểm tra số tiền và xác nhận booking + ticket.
        bookingService.confirmBookingAfterPayment(
                bookingId,
                paymentId
        );

        return paymentMapper.toPaymentResponse(payment);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public PaymentResponse cancelPayment(
            UUID paymentId
    ) {
        AppUser actor = currentUserService.requireActiveUser();

        UUID bookingId = paymentRepository
                .findBookingIdByPaymentId(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        // Cùng khóa booking với luồng thanh toán thành công.
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found"
                ));

        if (!booking.getUser().getId().equals(actor.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own this booking"
            );
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        // Payment đã kết thúc thất bại: trả kết quả cũ.
        // Giữ nguyên lý do thất bại ban đầu.
        if (payment.getStatus() == PaymentStatus.FAILED) {
            return paymentMapper.toPaymentResponse(payment);
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending payments can be cancelled"
            );
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason("CANCELLED_BY_USER");
        payment.setUpdatedAt(Instant.now());

        Payment saved = paymentRepository.save(payment);

        return paymentMapper.toPaymentResponse(saved);
    }

}
