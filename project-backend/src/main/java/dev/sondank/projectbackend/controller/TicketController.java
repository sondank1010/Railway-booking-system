package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.booking.TicketDetail;
import dev.sondank.projectbackend.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private final TicketService ticketService;

    @GetMapping("/me")
    public ResponseEntity<List<TicketDetail>> getMyTickets() {
        return ResponseEntity.ok(ticketService.getMyTickets());
    }

    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketDetail> getTicketDetailById(
            @PathVariable UUID ticketId
    ) {
        return ResponseEntity.ok(ticketService.getTicketDetailById(ticketId));
    }

    @GetMapping("/by-code/{ticketCode}")
    public ResponseEntity<TicketDetail> getTicketDetailByCode(
            @PathVariable String ticketCode
    ) {
        return ResponseEntity.ok(ticketService.getTicketDetailByCode(ticketCode));
    }
}
