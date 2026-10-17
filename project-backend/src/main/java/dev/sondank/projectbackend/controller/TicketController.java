package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.booking.TicketDetail;
import dev.sondank.projectbackend.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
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
    public ResponseEntity<List<TicketDetail>> getMyTickets(
            @RequestHeader("X-User-Id") UUID actorUserId
    ) {
        return ResponseEntity.ok(ticketService.getMyTickets(actorUserId));
    }

    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketDetail> getTicketDetailById(
            @PathVariable("ticketId") UUID ticketId,
            @RequestHeader("X-User-Id") UUID actorUserId
    ) {
        return ResponseEntity.ok(ticketService.getTicketDetailById(ticketId, actorUserId));
    }

    @GetMapping("/by-code/{ticketCode}")
    public ResponseEntity<TicketDetail> getTicketDetailByCode(
            @PathVariable("ticketCode") String ticketCode,
            @RequestHeader("X-User-Id") UUID actorUserId
    ) {
        return ResponseEntity.ok(ticketService.getTicketDetailByCode(ticketCode, actorUserId));
    }
}
