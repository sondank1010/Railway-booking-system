package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Ticket;
import dev.sondank.projectbackend.model.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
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
}
