package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.booking.BookingDetailResponse;
import dev.sondank.projectbackend.dto.booking.PassengerDetail;
import dev.sondank.projectbackend.dto.booking.TicketDetail;
import dev.sondank.projectbackend.model.Booking;
import dev.sondank.projectbackend.model.BookingPassenger;
import dev.sondank.projectbackend.model.Ticket;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    @Mapping(target = "userId", source = "user.id")
    BookingDetailResponse toDetailResponse(Booking booking);

    PassengerDetail toPassengerDetail(BookingPassenger passenger);

    @Mapping(target = "passengerId", source = "passenger.id")
    @Mapping(target = "tripId", source = "trip.id")
    @Mapping(target = "tripSeatId", source = "tripSeat.id")
    @Mapping(target = "originStopId", source = "originStop.id")
    @Mapping(target = "destinationStopId", source = "destinationStop.id")
    TicketDetail toTicketDetail(Ticket ticket);
}
