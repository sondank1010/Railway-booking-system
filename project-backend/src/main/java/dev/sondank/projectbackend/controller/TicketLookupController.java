package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.booking.TicketLookupResponse;
import dev.sondank.projectbackend.service.TicketLookupService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tickets/lookup")
public class TicketLookupController {
    private final TicketLookupService service;

    public record Request(@NotBlank @Pattern(regexp = "(?i)^(TK|BK)-[0-9]{6,19}$") String code,
                          @Size(max = 255) String contact) {}

    @PostMapping
    public ResponseEntity<TicketLookupResponse> lookup(@Valid @RequestBody Request request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.lookup(request.code(), request.contact()));
    }
}
