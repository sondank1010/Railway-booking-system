package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.TripSeat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TripSeatRepository extends JpaRepository<TripSeat, UUID> {
    List<TripSeat> findAllByTrip_IdOrderBySectionCodeAscSeatLabelAsc(UUID tripId);

    boolean existsBySeatTemplate_Id(UUID seatTemplateId);

    @EntityGraph(attributePaths = "seatTemplate")
    List<TripSeat> findAllByTrip_IdAndIdIn(
            UUID tripId,
            Collection<UUID> ids
    );
}
