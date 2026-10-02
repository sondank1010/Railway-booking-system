package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.seattemplate.SeatTemplateResponse;
import dev.sondank.projectbackend.dto.seattemplate.SeatTemplateUpdateRequest;
import dev.sondank.projectbackend.service.SeatTemplateService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/seats")
public class SeatTemplateController {

    private final SeatTemplateService seatTemplateService;

    @GetMapping("/{id}")
    public ResponseEntity<SeatTemplateResponse> getSeatTemplateById(@PathVariable UUID id) {
        SeatTemplateResponse seatTemplateResponse = seatTemplateService.getSeatTemplateById(id);
        return ResponseEntity.ok(seatTemplateResponse);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SeatTemplateResponse> updateSeatTemplate(
            @PathVariable UUID id,
            @RequestBody @Valid SeatTemplateUpdateRequest request ) {

        SeatTemplateResponse updatedSeatTemplate = seatTemplateService.updateSeatTemplate(id, request);
        return ResponseEntity.ok(updatedSeatTemplate);
    }

    @ApiResponse(responseCode = "204", description = "Deleted successfully")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSeatTemplate(@PathVariable UUID id) {
        seatTemplateService.deleteSeatTemplate(id);
        return ResponseEntity.noContent().build();
    }



}
