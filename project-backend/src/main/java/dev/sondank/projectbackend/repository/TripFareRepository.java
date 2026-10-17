package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.TripFare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TripFareRepository extends JpaRepository<TripFare, UUID> {
    List<TripFare>
    findAllByTrip_IdAndOriginStop_IdAndDestinationStop_IdAndSeatClassIn(
            UUID tripId,
            UUID originStopId,
            UUID destinationStopId,
            Collection<String> seatClasses
    );
}
