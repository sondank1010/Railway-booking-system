package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.booking.TicketDetail;
import dev.sondank.projectbackend.mapper.BookingMapper;
import dev.sondank.projectbackend.model.AppUser;
import dev.sondank.projectbackend.model.Ticket;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepository ticketRepository;
    private final CurrentUserService currentUserService;
    private final BookingMapper bookingMapper;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public TicketDetail getTicketDetailById(UUID ticketId) {
        AppUser actor = currentUserService.requireActiveUser();
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket not found"
                ));

        requireTicketAccess(ticket, actor);
        return bookingMapper.toTicketDetail(ticket);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public List<TicketDetail> getMyTickets() {
        AppUser actor = currentUserService.requireActiveUser();
        return ticketRepository.findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(actor.getId())
                .stream()
                .map(bookingMapper::toTicketDetail)
                .toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public TicketDetail getTicketDetailByCode(String ticketCode) {
        AppUser actor = currentUserService.requireActiveUser();
        Ticket ticket = ticketRepository.findByTicketCode(ticketCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket not found"
                ));

        requireTicketAccess(ticket, actor);
        return bookingMapper.toTicketDetail(ticket);
    }

    private void requireTicketAccess(Ticket ticket, AppUser actor) {
        boolean isOwner = ticket.getBooking().getUser().getId().equals(actor.getId());
        boolean isAdmin = actor.getRole() == AppUserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the booking owner or an admin can view this ticket"
            );
        }
    }
}
