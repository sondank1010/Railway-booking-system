package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.booking.BookingCreateRequest;
import dev.sondank.projectbackend.dto.booking.BookingDetailResponse;
import dev.sondank.projectbackend.mapper.BookingMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.Trip;
import dev.sondank.projectbackend.model.TripFare;
import dev.sondank.projectbackend.model.TripSeat;
import dev.sondank.projectbackend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final AppUserService appUserService;
    private final TripRepository tripRepository;
    private final TripStopRepository tripStopRepository;
    private final TripSeatRepository tripSeatRepository;
    private final TripFareRepository tripFareRepository;

    private final BookingRepository bookingRepository;
    private final BookingPassengerRepository bookingPassengerRepository;
    private final TicketRepository ticketRepository;

    private final BookingMapper bookingMapper;



    @Transactional
    public BookingDetailResponse createBooking(
            UUID actorUserId,
            BookingCreateRequest request
    ) {
        OffsetDateTime now = OffsetDateTime.now();
        AppUser user = appUserService.requireActiveUser(actorUserId);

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
    }

    private Trip requireBookableTrip(
            
    ) {




}
