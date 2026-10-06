package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.TripStop;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripStopRepository extends JpaRepository<TripStop, UUID> {
    Optional<TripStop> findByIdAndTrip_Id(UUID id, UUID tripId);
}
