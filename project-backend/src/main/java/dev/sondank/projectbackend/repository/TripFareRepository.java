package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.TripFare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TripFareRepository extends JpaRepository<TripFare, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"originStop", "destinationStop"})
    List<TripFare> findAllByTrip_Id(UUID tripId);

    List<TripFare>
    findAllByTrip_IdAndOriginStop_IdAndDestinationStop_IdAndSeatClassIn(
            UUID tripId,
            UUID originStopId,
            UUID destinationStopId,
            Collection<String> seatClasses
    );
}
