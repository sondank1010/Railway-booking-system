package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.seattemplate.SeatTemplateResponse;
import dev.sondank.projectbackend.dto.seattemplate.SeatTemplateUpdateRequest;
import dev.sondank.projectbackend.mapper.SeatTemplateMapper;
import dev.sondank.projectbackend.model.SeatTemplate;
import dev.sondank.projectbackend.repository.SeatTemplateRepository;
import dev.sondank.projectbackend.repository.TripSeatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SeatTemplateService {

    private final SeatTemplateRepository seatTemplateRepository;
    private final SeatTemplateMapper seatTemplateMapper;
    private final TripSeatRepository tripSeatRepository;

    @Transactional(readOnly = true)
    public SeatTemplateResponse getSeatTemplateById(UUID id) {
        SeatTemplate seat =  seatTemplateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seat template not found"));

        return seatTemplateMapper.toSeatTemplateResponse(seat);
    }


    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public SeatTemplateResponse updateSeatTemplate(
            UUID id,
            SeatTemplateUpdateRequest request
    ) {
        SeatTemplate existingSeat = seatTemplateRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seat template not found"
                ));

        if (request.seatClass() != null) {
            if (request.seatClass().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Seat class must not be blank");
            }
            if (!request.seatClass().equals(existingSeat.getSeatClass())
                    && tripSeatRepository.existsBySeatTemplate_Id(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Seat class cannot be changed after the template is used by a trip");
            }
        }

        UUID sectionId = existingSeat.getSection().getId();

        // Giá trị cuối cùng sau PATCH: field không gửi thì giữ giá trị cũ., tránh kiểm tra chính nó
        String finalSeatLabel = request.seatLabel() != null
                ? request.seatLabel()
                : existingSeat.getSeatLabel();

        Integer finalRowNumber = request.rowNumber() != null
                ? request.rowNumber()
                : existingSeat.getRowNumber();

        Integer finalColumnNumber = request.columnNumber() != null
                ? request.columnNumber()
                : existingSeat.getColumnNumber();

        if (seatTemplateRepository.existsBySection_IdAndSeatLabelAndIdNot(
                sectionId, finalSeatLabel, id
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat label already exists in this section"
            );
        }

        if (finalRowNumber != null && finalColumnNumber != null
                && seatTemplateRepository.existsBySection_IdAndRowNumberAndColumnNumberAndIdNot(
                sectionId, finalRowNumber, finalColumnNumber, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A seat already exists at this row and column"
            );
        }

        existingSeat.setSeatLabel(finalSeatLabel);
        existingSeat.setRowNumber(finalRowNumber);
        existingSeat.setColumnNumber(finalColumnNumber);

        if (request.seatClass() != null) {
            existingSeat.setSeatClass(request.seatClass());
        }

        if (request.seatType() != null) {
            existingSeat.setSeatType(request.seatType());
        }

        if (request.active() != null) {
            existingSeat.setActive(request.active());
        }

        SeatTemplate updatedSeat = seatTemplateRepository.save(existingSeat);
        return seatTemplateMapper.toSeatTemplateResponse(updatedSeat);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteSeatTemplate(UUID id) {
        SeatTemplate seat = seatTemplateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seat template not found"));

        try {
            seatTemplateRepository.delete(seat);
            seatTemplateRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat template is already in use and cannot be deleted"
            );
        }
    }
}
