package dev.sondank.projectbackend.dto.booking;

import dev.sondank.projectbackend.model.enums.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record TicketLookupResponse(String bookingCode, BookingStatus bookingStatus, List<Item> tickets) {
    public record Item(String ticketCode, String bookingCode, String passengerName,
                       String vehicleType, String vehicleName, String tripCode,
                       String originStation, String destinationStation,
                       Instant departureAt, Instant arrivalAt, String sectionCode,
                       String seatLabel, String seatType, BigDecimal priceAmount, String status) {}
}
