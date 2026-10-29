package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.trip.TripSeatLayoutResponse;
import dev.sondank.projectbackend.model.enums.TicketStatus;
import dev.sondank.projectbackend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TripSeatViewService {
    private final TripRepository trips;
    private final TripSeatRepository seats;
    private final TripFareRepository fares;
    private final TripStopRepository stops;
    private final TicketRepository tickets;

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public TripSeatLayoutResponse getLayout(UUID tripId) {
        if (!trips.existsById(tripId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found");
        Map<UUID, String> occupancy = new HashMap<>();
        // HELD remains reserved until the booking workflow releases the ticket.
        for (var entry : tickets.findSeatOccupancy(tripId, Set.of(TicketStatus.HELD, TicketStatus.CONFIRMED))) {
            occupancy.merge(entry.getSeatId(), entry.getStatus().name(),
                    (a,b) -> a.equals("CONFIRMED") || b.equals("CONFIRMED") ? "CONFIRMED" : "HELD");
        }
        var seatRows = seats.findAllByTrip_IdOrderBySectionCodeAscSeatLabelAsc(tripId).stream()
                .map(s -> new TripSeatLayoutResponse.Seat(s.getId(), s.getSectionCode(), s.getSeatLabel(), s.getSeatClass(),
                        s.getSeatType(), s.getRowNumber(), s.getColumnNumber(), s.getStatus(),
                        occupancy.getOrDefault(s.getId(), "AVAILABLE"))).toList();
        var fareRows = fares.findAllByTrip_Id(tripId).stream()
                .map(f -> new TripSeatLayoutResponse.Fare(f.getOriginStop().getStopSequence(),
                        f.getDestinationStop().getStopSequence(), f.getSeatClass(), f.getAmount())).toList();
        var stopRows = stops.findAllByTrip_IdOrderByStopSequenceAsc(tripId).stream()
                .map(s -> new TripSeatLayoutResponse.Stop(s.getStopSequence(), s.getStation().getName())).toList();
        return new TripSeatLayoutResponse(tripId, seatRows, fareRows, stopRows);
    }
}
