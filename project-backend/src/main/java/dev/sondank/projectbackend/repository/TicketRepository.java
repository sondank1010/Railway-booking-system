package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Ticket;
import dev.sondank.projectbackend.model.enums.TicketStatus;
import org.springframework.lang.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    @EntityGraph(attributePaths = {"passenger", "trip.vehicle", "tripSeat", "originStop.station", "destinationStop.station"})
    List<Ticket> findAllByBooking_IdOrderByCreatedAtAscIdAsc(UUID bookingId);
    @Override
    @NonNull
    @EntityGraph(attributePaths = "booking")
    Optional<Ticket> findById(@NonNull UUID id);

    @EntityGraph(attributePaths = "booking")
    Optional<Ticket> findByTicketCode(String ticketCode);

    List<Ticket> findAllByBooking_User_IdOrderByCreatedAtDescIdDesc(UUID userId);

    @Query("""
            select distinct t.tripSeat.id
            from Ticket t
            where t.trip.id = :tripId
              and t.tripSeat.id in :seatIds
              and t.status in :statuses
              and t.originSequence < :destinationSequence
              and t.destinationSequence > :originSequence
            """)
    Set<UUID> findConflictingSeatIds(
            @Param("tripId") UUID tripId,
            @Param("seatIds") Collection<UUID> seatIds,
            @Param("statuses") Collection<TicketStatus> statuses,
            @Param("originSequence") int originSequence,
            @Param("destinationSequence") int destinationSequence
    );

    interface SeatOccupancy {
        UUID getSeatId();
        TicketStatus getStatus();
    }
    @Query("select distinct t.tripSeat.id as seatId, t.status as status from Ticket t where t.trip.id = :tripId and t.status in :statuses")
    List<SeatOccupancy> findSeatOccupancy(@Param("tripId") UUID tripId, @Param("statuses") Collection<TicketStatus> statuses);

    @Query(
            value = "SELECT nextval('public.ticket_code_seq')",
            nativeQuery = true
    )
    Long nextTicketCodeNumber();
}
