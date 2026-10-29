package dev.sondank.projectbackend.service;
import dev.sondank.projectbackend.model.TripSeat;
import dev.sondank.projectbackend.model.enums.*;
import dev.sondank.projectbackend.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class TripSeatViewServiceTest {
    @Mock TripRepository trips;
    @Mock TripSeatRepository seats;
    @Mock TripFareRepository fares;
    @Mock TripStopRepository stops;
    @Mock TicketRepository tickets;
    @InjectMocks TripSeatViewService service;
    @Test void readsSnapshotAndConfirmedOccupancyWinsOverHold() {
        UUID tripId = UUID.randomUUID(), seatId = UUID.randomUUID();
        when(trips.existsById(tripId)).thenReturn(true);
        TripSeat seat = new TripSeat(); seat.setId(seatId); seat.setSeatLabel("T1-A1");
        seat.setSeatClass("VIP"); seat.setRowNumber(2); seat.setColumnNumber(4); seat.setStatus(TripSeatStatus.ACTIVE);
        when(seats.findAllByTrip_IdOrderBySectionCodeAscSeatLabelAsc(tripId)).thenReturn(List.of(seat));
        TicketRepository.SeatOccupancy held = mock(TicketRepository.SeatOccupancy.class), booked = mock(TicketRepository.SeatOccupancy.class);
        when(held.getSeatId()).thenReturn(seatId); when(held.getStatus()).thenReturn(TicketStatus.HELD);
        when(booked.getSeatId()).thenReturn(seatId); when(booked.getStatus()).thenReturn(TicketStatus.CONFIRMED);
        when(tickets.findSeatOccupancy(eq(tripId), any())).thenReturn(List.of(held, booked));
        var result = service.getLayout(tripId).seats().get(0);
        assertEquals("VIP", result.seatClass()); assertEquals(2, result.rowNumber());
        assertEquals("CONFIRMED", result.occupancy());
        assertNull(seat.getSeatTemplate()); // No live template or lazy association is needed.
    }
    @Test void missingTripIsNotPresentedAsEmptyLayout() {
        assertThrows(ResponseStatusException.class, () -> service.getLayout(UUID.randomUUID()));
        verifyNoInteractions(seats, fares, stops, tickets);
    }
}
