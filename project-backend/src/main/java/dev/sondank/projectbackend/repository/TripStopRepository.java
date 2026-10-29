package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.TripStop;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripStopRepository extends JpaRepository<TripStop, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "station")
    java.util.List<TripStop> findAllByTrip_IdOrderByStopSequenceAsc(UUID tripId);

    Optional<TripStop> findByIdAndTrip_Id(UUID id, UUID tripId);
}
