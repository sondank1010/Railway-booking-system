package dev.sondank.projectbackend.dto.trip;

import dev.sondank.projectbackend.model.enums.SeatType;
import dev.sondank.projectbackend.model.enums.TripSeatStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record TripSeatLayoutResponse(UUID tripId, List<Seat> seats, List<Fare> fares,
                                     List<Stop> stops) {
    public record Seat(UUID id, String sectionCode, String seatLabel, String seatClass,
                       SeatType seatType, Integer rowNumber, Integer columnNumber,
                       TripSeatStatus status, String occupancy) {}
    public record Fare(int originSequence, int destinationSequence, String seatClass, BigDecimal amount) {}
    public record Stop(int sequence, String stationName) {}
}
