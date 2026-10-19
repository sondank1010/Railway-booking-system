package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.seattemplate.SeatTemplateUpdateRequest;
import dev.sondank.projectbackend.mapper.SeatTemplateMapper;
import dev.sondank.projectbackend.model.SeatTemplate;
import dev.sondank.projectbackend.model.VehicleSection;
import dev.sondank.projectbackend.repository.SeatTemplateRepository;
import dev.sondank.projectbackend.repository.TripSeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeatTemplateClassTest {
    @Mock private SeatTemplateRepository seatTemplateRepository;
    @Mock private TripSeatRepository tripSeatRepository;
    @Mock private SeatTemplateMapper seatTemplateMapper;
    @InjectMocks private SeatTemplateService service;
    private SeatTemplate seat;

    @BeforeEach
    void setup() {
        seat = new SeatTemplate();
        seat.setId(UUID.randomUUID());
        seat.setSeatClass("ECO");
        seat.setSeatLabel("A01");
        VehicleSection section = new VehicleSection();
        section.setId(UUID.randomUUID());
        seat.setSection(section);
        when(seatTemplateRepository.findByIdForUpdate(seat.getId())).thenReturn(Optional.of(seat));
    }

    private SeatTemplateUpdateRequest request(String seatClass) {
        return new SeatTemplateUpdateRequest(null, seatClass, null, null, null, null);
    }

    @Test
    void rejectsChangingClassUsedByExistingTrips() {
        when(tripSeatRepository.existsBySeatTemplate_Id(seat.getId())).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateSeatTemplate(seat.getId(), request("VIP")));
        assertEquals(409, error.getStatusCode().value());
        assertEquals("ECO", seat.getSeatClass());
        verify(seatTemplateRepository, never()).save(any());
    }

    @Test
    void allowsChangingClassBeforeFirstTrip() {
        when(seatTemplateRepository.save(seat)).thenReturn(seat);
        service.updateSeatTemplate(seat.getId(), request("VIP"));
        assertEquals("VIP", seat.getSeatClass());
        verify(tripSeatRepository).existsBySeatTemplate_Id(seat.getId());
    }

    @Test
    void allowsResendingSameClass() {
        when(seatTemplateRepository.save(seat)).thenReturn(seat);
        service.updateSeatTemplate(seat.getId(), request("ECO"));
        verifyNoInteractions(tripSeatRepository);
        assertEquals("ECO", seat.getSeatClass());
    }

    @Test
    void rejectsBlankClass() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.updateSeatTemplate(seat.getId(), request(" ")));
        assertEquals(400, error.getStatusCode().value());
        verify(seatTemplateRepository, never()).save(any());
    }
}
