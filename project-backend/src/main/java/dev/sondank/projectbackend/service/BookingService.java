package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.booking.BookingCreateRequest;
import dev.sondank.projectbackend.dto.booking.BookingDetailResponse;
import dev.sondank.projectbackend.dto.booking.BookingShortResponse;
import dev.sondank.projectbackend.dto.booking.PassengerRequest;
import dev.sondank.projectbackend.exception.BookingAccessDeniedException;
import dev.sondank.projectbackend.mapper.BookingMapper;
import dev.sondank.projectbackend.model.*;
import dev.sondank.projectbackend.model.enums.*;
import dev.sondank.projectbackend.repository.*;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final CurrentUserService currentUserService;
    private final TripRepository tripRepository;
    private final TripStopRepository tripStopRepository;
    private final TripSeatRepository tripSeatRepository;
    private final TripFareRepository tripFareRepository;
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final BookingPassengerRepository bookingPassengerRepository;
    private final TicketRepository ticketRepository;

    private final BookingMapper bookingMapper;

    //cho thanh toan trong bao nhieu lau (PENDING trong bao lau)
    private static final Duration BOOKING_HOLD_DURATION =
            Duration.ofMinutes(15);


    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public BookingDetailResponse createBooking(
            BookingCreateRequest request
    ) {
        OffsetDateTime now = OffsetDateTime.now();
        Instant createdAt = now.toInstant();
        AppUser user = currentUserService.requireActiveUser();

        Trip trip = requireBookableTrip(request.tripId(), now);

        BookingSegment segment = resolveSegment(
                trip,
                request.originStopId(),
                request.destinationStopId()
        );

        Map<UUID, TripSeat> seats = resolveRequestedSeats(
                trip,
                request.passengers()
        );

        requireSeatsAvailable(seats, segment);

        Map<String, TripFare> fares = resolveFares(
                trip,
                segment,
                seats.values()
        );

        BigDecimal totalAmount = calculateTotalAmount(
                seats.values(),
                fares
        );

        Instant expiresAt = createdAt.plus(BOOKING_HOLD_DURATION);

        // Không giữ ghế vượt quá thời điểm khởi hành.
        Instant departureAt = trip.getDepartureAt().toInstant();

        if (expiresAt.isAfter(departureAt)) {
            expiresAt = departureAt;
        }

        Booking booking = createBookingEntity(
                user,
                totalAmount,
                createdAt,
                expiresAt
        );

        try {
            // 1. Lưu parent trước.
            Booking savedBooking = bookingRepository.save(booking);

            List<Ticket> tickets = new ArrayList<>();

            for (PassengerRequest passengerRequest : request.passengers()) {
                // 2. Tạo và lưu hành khách thuộc booking.
                BookingPassenger passenger = createPassenger(
                        savedBooking,
                        passengerRequest,
                        createdAt
                );

                BookingPassenger savedPassenger =
                        bookingPassengerRepository.save(passenger);

                savedBooking.getPassengers().add(savedPassenger);

                // 3. Lấy đúng ghế và giá cho hành khách này.
                TripSeat seat = seats.get(passengerRequest.tripSeatId());

                String seatClass = seat.getSeatTemplate().getSeatClass();
                BigDecimal priceAmount = fares.get(seatClass).getAmount();

                // 4. Tạo ticket nối booking, hành khách và ghế.
                Ticket ticket = createTicket(
                        savedBooking,
                        savedPassenger,
                        segment,
                        seat,
                        priceAmount,
                        createdAt
                );

                tickets.add(ticket);

                // Đồng bộ hai chiều association trong bộ nhớ.
                savedBooking.getTickets().add(ticket);
                savedPassenger.getTickets().add(ticket);
            }

            // 5. Persist ticket và kiểm tra constraint database.
            ticketRepository.saveAllAndFlush(tickets);

            // 6. Trả DTO khi transaction vẫn đang mở.
            return bookingMapper.toDetailResponse(savedBooking);

        } catch (DataIntegrityViolationException exception) {
            if (hasSqlState(exception)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "One or more seats are no longer available",
                        exception
                );
            }

            throw exception;
        }

    }

    private boolean hasSqlState(
            Throwable exception
    ) {
        Throwable cause = exception;

        while (cause != null) {
            if (cause instanceof SQLException sqlException
                    && "23P01".equals(sqlException.getSQLState())) {
                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }

    private @NonNull Trip requireBookableTrip(
            UUID tripId,
            OffsetDateTime now
    ) {

        //Kiem tra trip co khong
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Trip not found"
                ));

        //Kiem tra trip co open de dat khong
        if (trip.getStatus() != TripStatus.SCHEDULED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trip is not available for booking"
            );
        }

        Instant currentTime = now.toInstant();

        //kiem tra mo dat ve chua
        if (trip.getBookingOpenAt() != null
                && currentTime.isBefore(trip.getBookingOpenAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has not opened yet"
            );
        }

        //kiem tra dong dat ve chua
        if (trip.getBookingCloseAt() != null
                && !currentTime.isBefore(trip.getBookingCloseAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has closed"
            );
        }

        //kiem tra trip co khoi hanh chua
        if(!currentTime.isBefore(trip.getDepartureAt().toInstant())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trip has already departed"
            );
        }

        return trip;
    }

    private record BookingSegment(
            Trip trip,
            TripStop originStop,
            TripStop destinationStop
    ){
        int originSequence() {
            return originStop.getStopSequence();
        }

        int destinationSequence() {
            return destinationStop.getStopSequence();
        }
    }

    private BookingSegment resolveSegment(
            Trip trip,
            UUID originStopId,
            UUID destinationStopId
    ) {
        TripStop originStop = tripStopRepository.findByIdAndTrip_Id(originStopId, trip.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Origin stop not found for this trip or does not belong to this trip"
                ));

        TripStop destinationStop = tripStopRepository.findByIdAndTrip_Id(destinationStopId, trip.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Destination stop not found for this trip or does not belong to this trip"
                ));

        if (originStop.getStopSequence() >= destinationStop.getStopSequence()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Origin stop must be before destination stop"
            );
        }

        return new BookingSegment(trip, originStop, destinationStop);

    }

//        User có chọn trùng cùng một tripSeatId không.
//        Các tripSeatId đó có tồn tại trong DB không.
//        Các ghế đó có thuộc đúng trip đang booking không.
//        Ghế có bị block/inactive không
//        Xác thực danh sách ghế user gửi lên có hợp lệ không
    private Map<UUID, TripSeat> resolveRequestedSeats(
            Trip trip,
            List<PassengerRequest> passengers
    ) {
        Set<UUID> requestedSeatIds = new LinkedHashSet<>();

        for (PassengerRequest passenger : passengers) {
            boolean added = requestedSeatIds.add(passenger.tripSeatId());

            if (!added) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The same trip seat cannot be selected more than once"
                );
            }
        }

        List<TripSeat> foundSeats =
                tripSeatRepository.findAllByTrip_IdAndIdIn(
                        trip.getId(),
                        requestedSeatIds
                );

        Map<UUID, TripSeat> seatsById = new LinkedHashMap<>();

        for (TripSeat seat : foundSeats) {
            seatsById.put(seat.getId(), seat);
        }

        for (UUID requestedSeatId : requestedSeatIds) {
            TripSeat seat = seatsById.get(requestedSeatId);

            if (seat == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trip seat does not exist or does not belong to this trip: "
                                + requestedSeatId
                );
            }

            if (seat.getStatus() != TripSeatStatus.ACTIVE) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Trip seat is blocked: " + seat.getSeatLabel()
                );
            }
        }

        return seatsById;
    }

//    Kiểm tra ghế đó còn trống trên đoạn hành trình user muốn đi không.
    private void requireSeatsAvailable(
            Map<UUID, TripSeat> seats,
            BookingSegment segment
    ) {
        Set<UUID> conflictingSeatIds =
                ticketRepository.findConflictingSeatIds(
                        segment.trip().getId(),
                        seats.keySet(),
                        Set.of(
                                TicketStatus.HELD,
                                TicketStatus.CONFIRMED
                        ),
                        segment.originSequence(),
                        segment.destinationSequence()
                );

        if (!conflictingSeatIds.isEmpty()) {
            List<String> conflictingSeatLabels =
                    conflictingSeatIds.stream()
                            .map(seatId -> seats.get(seatId).getSeatLabel())
                            .sorted()
                            .toList();

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seats are not available for this segment: "
                            + String.join(", ", conflictingSeatLabels)
            );
        }
    }

    private Map<String, TripFare> resolveFares(
            Trip trip,
            BookingSegment segment,
            Collection<TripSeat> seats
    ) {
        Set<String> requestedSeatClasses = getRequestedSeatClasses(seats);

        List<TripFare> foundFares =
                tripFareRepository
                        .findAllByTrip_IdAndOriginStop_IdAndDestinationStop_IdAndSeatClassIn(
                                trip.getId(),
                                segment.originStop().getId(),
                                segment.destinationStop().getId(),
                                requestedSeatClasses
                        );

        Map<String, TripFare> faresByClass = new LinkedHashMap<>();

        for (TripFare fare : foundFares) {
            faresByClass.put(fare.getSeatClass(), fare);
        }

        for (String seatClass : requestedSeatClasses) {
            TripFare fare = faresByClass.get(seatClass);

            if (fare == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Fare has not been configured for seat class: "
                                + seatClass
                );
            }

            if (fare.getAmount() == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Fare amount has not been configured for seat class: "
                                + seatClass
                );
            }

            if (fare.getAmount().signum() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Fare amount must not be negative for seat class: "
                                + seatClass
                );
            }
        }

        return faresByClass;
    }

    private static @NonNull Set<String> getRequestedSeatClasses(Collection<TripSeat> seats) {
        Set<String> requestedSeatClasses = new LinkedHashSet<>();

        for (TripSeat seat : seats) {
            SeatTemplate template = seat.getSeatTemplate();

            if (template == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Seat has no template for pricing: "
                                + seat.getSeatLabel()
                );
            }

            String seatClass = template.getSeatClass();

            if (seatClass == null || seatClass.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Seat class has not been configured: "
                                + seat.getSeatLabel()
                );
            }

            requestedSeatClasses.add(seatClass);
        }
        return requestedSeatClasses;
    }

    private BigDecimal calculateTotalAmount(
            Collection<TripSeat> seats,
            Map<String, TripFare> fares
    ) {
        BigDecimal total = BigDecimal.ZERO;

        for (TripSeat seat : seats) {
            String seatClass = seat.getSeatTemplate().getSeatClass();

            TripFare fare = fares.get(seatClass);

            total = total.add(fare.getAmount());
        }

        return total;
    }

    private String generateBookingCode() {
        long number = bookingRepository.nextBookingCodeNumber();

        return String.format(Locale.ROOT, "BK-%06d", number);
    }

    private String generateTicketCode() {
        long number = ticketRepository.nextTicketCodeNumber();

        return String.format(Locale.ROOT, "TK-%06d", number);
    }

    private Booking createBookingEntity(
            AppUser user,
            BigDecimal totalAmount,
            Instant now,
            Instant expiresAt
    ) {
        Booking booking = new Booking();

        booking.setBookingCode(generateBookingCode());
        booking.setUser(user);
        booking.setStatus(BookingStatus.PENDING);
        booking.setTotalAmount(totalAmount);

        booking.setExpiresAt(expiresAt);
        booking.setConfirmedAt(null);

        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);

        return booking;
    }

    private BookingPassenger createPassenger(
            Booking booking,
            PassengerRequest request,
            Instant now
    ) {
        BookingPassenger passenger = new BookingPassenger();

        passenger.setBooking(booking);

        passenger.setFirstName(request.firstName());
        passenger.setLastName(request.lastName());
        passenger.setIdentityNumber(request.identityNumber());
        passenger.setPassengerType(request.passengerType());
        passenger.setPhone(request.phone());
        passenger.setEmail(request.email());

        passenger.setCreatedAt(now);

        return passenger;
    }

    private Ticket createTicket(
            Booking booking,
            BookingPassenger passenger,
            BookingSegment segment,
            TripSeat seat,
            BigDecimal priceAmount,
            Instant now
    ) {
        Ticket ticket = new Ticket();

        ticket.setTicketCode(generateTicketCode());

        ticket.setBooking(booking);
        ticket.setPassenger(passenger);

        ticket.setTrip(segment.trip());
        ticket.setTripSeat(seat);
        ticket.setOriginStop(segment.originStop());
        ticket.setDestinationStop(segment.destinationStop());

        // Snapshot chặng, tên ghế và giá tại thời điểm đặt.
        ticket.setOriginSequence(segment.originSequence());
        ticket.setDestinationSequence(segment.destinationSequence());
        ticket.setSeatLabel(seat.getSeatLabel());
        ticket.setPriceAmount(priceAmount);

        ticket.setStatus(TicketStatus.HELD);
        ticket.setHeldUntil(booking.getExpiresAt());

        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);

        return ticket;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public List<BookingShortResponse> getMyBookings() {
        AppUser actor = currentUserService.requireActiveUser();
        return bookingRepository.findShortResponsesByUserId(actor.getId());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public BookingDetailResponse getBookingDetailById(
            UUID bookingId
    ) {
        AppUser actor = currentUserService.requireActiveUser();

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found"
                ));

        boolean isOwner = booking.getUser().getId().equals(actor.getId());
        boolean isAdmin = actor.getRole() == AppUserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new BookingAccessDeniedException();
        }

        return bookingMapper.toDetailResponse(booking);
    }

    private Booking requireBookingForUpdate(UUID bookingId) {
        return bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found"
                ));
    }

    private void requireBookingOwner(Booking booking, UUID actorUserId) {
        if (!booking.getUser().getId().equals(actorUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the booking owner can cancel this booking"
            );
        }
    }

    private boolean isBookingHoldExpired(Booking booking, Instant now) {
        if (booking.getExpiresAt() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pending booking has no expiration time"
            );
        }

        //including time of Expiration
        return !now.isBefore(booking.getExpiresAt());
    }

    private void requireHeldTickets(Booking booking) {
        if (booking.getTickets().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has no tickets"
            );
        }

        boolean allHeld = booking.getTickets().stream()
                .allMatch(ticket -> ticket.getStatus() == TicketStatus.HELD);

        if (!allHeld) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pending booking contains tickets that are not held"
            );
        }
    }

    private void releaseHeldBooking(
            Booking booking,
            BookingStatus targetStatus,
            Instant now
    ) {
        requireHeldTickets(booking);

        booking.setStatus(targetStatus);
        booking.setUpdatedAt(now);

        for (Ticket ticket : booking.getTickets()) {
            ticket.setStatus(TicketStatus.RELEASED);
            ticket.setHeldUntil(null);
            ticket.setUpdatedAt(now);
        }
    }

    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public BookingDetailResponse cancelBooking(
            UUID bookingId
    ) {
        AppUser actor = currentUserService.requireActiveUser();

        //Ton tai booking k
        Booking booking = requireBookingForUpdate(bookingId);

        // Co dung user k
        requireBookingOwner(booking, actor.getId());

        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.EXPIRED) {
            return bookingMapper.toDetailResponse(booking);
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending bookings can be cancelled"
            );
        }

        boolean hasSuccessfulPayment =
                paymentRepository.existsByBooking_IdAndStatus(
                        bookingId,
                        PaymentStatus.SUCCEEDED
                );

        if (hasSuccessfulPayment) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking already has a successful payment"
            );
        }

        // Lấy thời gian sau khi đã lấy được khóa.
        Instant now = Instant.now();

        BookingStatus targetStatus = isBookingHoldExpired(booking, now)
                ? BookingStatus.EXPIRED
                : BookingStatus.CANCELLED;

        releaseHeldBooking(booking, targetStatus, now);

        String failureReason = targetStatus == BookingStatus.EXPIRED
                ? "BOOKING_EXPIRED"
                : "BOOKING_CANCELLED";

        List<Payment> payments =
                paymentRepository.findAllPaymentsByBookingId(bookingId);

        for (Payment payment : payments) {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(failureReason);
                payment.setUpdatedAt(now);
            }
        }
        
        return bookingMapper.toDetailResponse(booking);
    }

    @Transactional
    public BookingDetailResponse confirmBookingAfterPayment(
            UUID bookingId,
            UUID paymentId
    ) {
        Booking booking = requireBookingForUpdate(bookingId);

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        if (!payment.getBooking().getId().equals(bookingId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment does not belong to this booking"
            );
        }

        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment has not succeeded"
            );
        }

        if (payment.getAmount() == null
                || booking.getTotalAmount() == null
                || payment.getAmount().compareTo(booking.getTotalAmount()) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment amount does not match booking total"
            );
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            return bookingMapper.toDetailResponse(booking);
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending bookings can be confirmed"
            );
        }

        Instant now = Instant.now();

        if (isBookingHoldExpired(booking, now)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has expired"
            );
        }

        requireHeldTickets(booking);

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedAt(now);
        booking.setUpdatedAt(now);

        for (Ticket ticket : booking.getTickets()) {
            ticket.setStatus(TicketStatus.CONFIRMED);
            ticket.setHeldUntil(null);
            ticket.setUpdatedAt(now);
        }

        return bookingMapper.toDetailResponse(booking);
    }

    @Transactional
    public boolean expireBookingIfDue(UUID bookingId) {
        Booking booking = requireBookingForUpdate(bookingId);

        if (booking.getStatus() != BookingStatus.PENDING) {
            return false;
        }

        Instant now = Instant.now();

        if (!isBookingHoldExpired(booking, now)) {
            return false;
        }

        releaseHeldBooking(booking, BookingStatus.EXPIRED, now);

        //Xoa them ca payment neu co
        List<Payment> pendingPayments = paymentRepository
                .findAllPaymentsByBookingId(bookingId)
                .stream()
                .filter(payment ->
                        payment.getStatus() == PaymentStatus.PENDING
                )
                .toList();

        for (Payment payment : pendingPayments) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("BOOKING_EXPIRED");
            payment.setUpdatedAt(now);
        }

        return true;
    }

}
