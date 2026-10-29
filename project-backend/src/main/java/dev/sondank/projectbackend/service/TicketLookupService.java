package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.booking.TicketLookupResponse;
import dev.sondank.projectbackend.model.*;
import dev.sondank.projectbackend.model.enums.AppUserRole;
import dev.sondank.projectbackend.repository.BookingRepository;
import dev.sondank.projectbackend.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TicketLookupService {
    private final BookingRepository bookings;
    private final TicketRepository tickets;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    public TicketLookupResponse lookup(String rawCode, String contact) {
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        Ticket ticket = code.startsWith("TK-")
                ? tickets.findByTicketCode(code).orElseThrow(TicketLookupService::notFound) : null;
        Booking booking = ticket != null ? ticket.getBooking()
                : bookings.findByBookingCode(code).orElseThrow(TicketLookupService::notFound);
        requireAccess(booking, contact);
        List<Ticket> results = ticket == null
                ? tickets.findAllByBooking_IdOrderByCreatedAtAscIdAsc(booking.getId()) : List.of(ticket);
        return new TicketLookupResponse(booking.getBookingCode(), booking.getStatus(),
                results.stream().map(this::toItem).toList());
    }

    private void requireAccess(Booking booking, String contact) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            AppUser actor = currentUserService.requireActiveUser();
            if (!booking.getUser().getId().equals(actor.getId()) && actor.getRole() != AppUserRole.ADMIN) {
                throw notFound();
            }
            return;
        }
        AppUser owner = booking.getUser();
        String value = contact == null ? "" : contact.trim();
        if (value.isEmpty() || !(value.equalsIgnoreCase(owner.getEmail())
                || (owner.getPhone() != null && phone(value).equals(phone(owner.getPhone())) && !phone(value).isEmpty()))) {
            throw notFound();
        }
    }

    private static String phone(String value) {
        if (!value.matches("[+0-9\\s().-]+")) return "";
        String normalized = value.replaceAll("[^0-9]", "");
        return normalized.startsWith("84") ? "0" + normalized.substring(2) : normalized;
    }

    private TicketLookupResponse.Item toItem(Ticket ticket) {
        var passenger = ticket.getPassenger();
        var vehicle = ticket.getTrip().getVehicle();
        var seat = ticket.getTripSeat();
        return new TicketLookupResponse.Item(ticket.getTicketCode(), ticket.getBooking().getBookingCode(),
                passenger.getLastName() + " " + passenger.getFirstName(),
                vehicle.getVehicleType().name(), vehicle.getName(), ticket.getTrip().getTripCode(),
                ticket.getOriginStop().getStation().getName(), ticket.getDestinationStop().getStation().getName(),
                ticket.getOriginStop().getDepartureAt(), ticket.getDestinationStop().getArriveAt(),
                seat.getSectionCode(), ticket.getSeatLabel(), seat.getSeatType().name(),
                ticket.getPriceAmount(), ticket.getStatus().name());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No matching booking or ticket");
    }
}
