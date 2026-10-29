package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.trip.TripUpdateRequest;
import dev.sondank.projectbackend.mapper.TripMapper;
import dev.sondank.projectbackend.model.Trip;
import dev.sondank.projectbackend.model.enums.TripStatus;
import dev.sondank.projectbackend.repository.TripRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripStatusTest {
    @Mock private TripRepository tripRepository;
    @Mock private TripMapper tripMapper;
    @InjectMocks private TripService tripService;

    static Stream<Object[]> transitions() {
        return Stream.of(TripStatus.values()).flatMap(from ->
                Stream.of(TripStatus.values()).map(to -> new Object[]{from, to}));
    }

    @ParameterizedTest
    @MethodSource("transitions")
    void enforcesLifecycleIncludingTerminalStates(TripStatus from, TripStatus to) {
        Trip trip = new Trip();
        trip.setId(UUID.randomUUID());
        trip.setStatus(from);
        when(tripRepository.findByIdForUpdate(trip.getId())).thenReturn(Optional.of(trip));
        TripUpdateRequest request = new TripUpdateRequest();
        request.setStatus(to);

        boolean allowed = from == to
                || from == TripStatus.SCHEDULED && to == TripStatus.BOARDING
                || from == TripStatus.BOARDING && to == TripStatus.DEPARTED
                || from == TripStatus.DEPARTED && to == TripStatus.ARRIVED;

        if (allowed) {
            when(tripRepository.saveAndFlush(trip)).thenReturn(trip);
            tripService.updateTrip(trip.getId(), request);
            assertEquals(to, trip.getStatus());
            verify(tripRepository).saveAndFlush(trip);
        } else {
            ResponseStatusException error = assertThrows(ResponseStatusException.class,
                    () -> tripService.updateTrip(trip.getId(), request));
            assertEquals(409, error.getStatusCode().value());
            assertEquals(from, trip.getStatus());
            verify(tripRepository, never()).saveAndFlush(any());
        }
    }
}
