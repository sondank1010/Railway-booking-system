package dev.sondank.projectbackend.service;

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
    private final AppUserService appUserService;
    private final BookingMapper bookingMapper;

    @Transactional(readOnly = true)
    public TicketDetail getTicketDetailById(UUID ticketId, UUID actorUserId) {
        AppUser actor = appUserService.requireActiveUser(actorUserId);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket not found"
                ));

        requireTicketAccess(ticket, actor);
        return bookingMapper.toTicketDetail(ticket);
    }

    @Transactional(readOnly = true)
    public List<TicketDetail> getMyTickets(UUID actorUserId) {
        AppUser actor = appUserService.requireActiveUser(actorUserId);
        return ticketRepository.findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(actor.getId())
                .stream()
                .map(bookingMapper::toTicketDetail)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketDetail getTicketDetailByCode(String ticketCode, UUID actorUserId) {
        AppUser actor = appUserService.requireActiveUser(actorUserId);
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
