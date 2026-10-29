package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.trip.*;
import dev.sondank.projectbackend.model.*;
import dev.sondank.projectbackend.model.enums.*;
import dev.sondank.projectbackend.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DirectTripInitializationTest {
    @Mock RouteStopRepository routeStopRepository;
    @Mock StationRepository stationRepository;
    @Mock SeatTemplateRepository seatTemplateRepository;
    @Mock TripStopRepository tripStopRepository;
    @Mock TripSeatRepository tripSeatRepository;
    @Mock TripFareRepository tripFareRepository;
    @InjectMocks TripInitializationService service;

    @Test void initializesTwoEndpointsWithoutRouteStopsAndCopiesActiveTemplates() {
        UUID origin = UUID.randomUUID(), destination = UUID.randomUUID();
        Trip trip = trip();
        Station from = station(origin), to = station(destination);
        when(stationRepository.findById(origin)).thenReturn(Optional.of(from));
        when(stationRepository.findById(destination)).thenReturn(Optional.of(to));
        SeatTemplate template = new SeatTemplate();
        template.setSeatLabel("T01-A1"); template.setSeatClass("ECO"); template.setSeatType(SeatType.SEAT);
        VehicleSection section = new VehicleSection(); section.setCode("T01"); template.setSection(section);
        when(seatTemplateRepository.findActiveSeatsByVehicleId(trip.getVehicle().getId())).thenReturn(List.of(template));
        service.initialize(trip, request(trip, origin, destination));
        assertEquals(2, trip.getStops().size());
        assertEquals(from, trip.getStops().get(0).getStation());
        assertNull(trip.getStops().get(0).getArriveAt());
        assertEquals(trip.getDepartureAt().toInstant(), trip.getStops().get(0).getDepartureAt());
        assertEquals(to, trip.getStops().get(1).getStation());
        assertEquals(trip.getArrivalAt().toInstant(), trip.getStops().get(1).getArriveAt());
        assertEquals(1, trip.getSeats().size());
        assertEquals(template, trip.getSeats().get(0).getSeatTemplate());
        assertEquals(1, trip.getFares().size());
        verifyNoInteractions(routeStopRepository);
    }
    @Test void rejectsIdenticalEndpointsBeforeWritingAnything() {
        Trip trip = trip(); UUID station = UUID.randomUUID();
        assertThrows(ResponseStatusException.class, () -> service.initialize(trip, request(trip, station, station)));
        verifyNoInteractions(tripStopRepository, tripSeatRepository, tripFareRepository);
    }
    private Trip trip() {
        Trip trip = new Trip(); Vehicle vehicle = new Vehicle(); vehicle.setId(UUID.randomUUID()); trip.setVehicle(vehicle);
        Route route = new Route(); route.setTransportType(TransportType.RAILWAY); trip.setRoute(route);
        trip.setDepartureAt(OffsetDateTime.parse("2026-11-01T08:00:00+07:00"));
        trip.setArrivalAt(OffsetDateTime.parse("2026-11-01T12:00:00+07:00")); return trip;
    }
    private Station station(UUID id) { Station s = new Station(); s.setId(id); s.setIsActive(true); s.setStationType(StationType.RAILWAY); return s; }
    private TripCreateRequest request(Trip trip, UUID origin, UUID destination) {
        return new TripCreateRequest("SE1", UUID.randomUUID(), trip.getVehicle().getId(), trip.getDepartureAt(), trip.getArrivalAt(), TripStatus.SCHEDULED,
                null, null, origin, destination, null, List.of(new TripFareCreateRequest(1, 2, "ECO", new BigDecimal("150000"))));
    }
}
