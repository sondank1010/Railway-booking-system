package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.dto.trip.TripResponse;
import dev.sondank.projectbackend.model.Trip;
import dev.sondank.projectbackend.model.enums.TripStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface TripRepository extends JpaRepository<Trip, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :tripId")
    Optional<Trip> findByIdForUpdate(@Param("tripId") UUID tripId);

    boolean existsByTripCode(String tripCode);

    @Query(value = """
            select new dev.sondank.projectbackend.dto.trip.TripResponse(
                t.id, t.tripCode, t.route.id, t.vehicle.id, t.departureAt,
                t.arrivalAt, t.status, t.bookingOpenAt, t.bookingCloseAt,
                t.createdAt, t.updatedAt
            )
            from Trip t
            where (cast(:tripCode as String) is null
                   or lower(t.tripCode) = lower(cast(:tripCode as String)))
              and (:routeId is null or t.route.id = :routeId)
              and (:vehicleId is null or t.vehicle.id = :vehicleId)
              and (cast(:status as String) is null or t.status = :status)
              and (cast(:departureFrom as String) is null or t.departureAt >= :departureFrom)
              and (cast(:departureTo as String) is null or t.departureAt < :departureTo)
            """, countQuery = """
            select count(t)
            from Trip t
            where (cast(:tripCode as String) is null
                   or lower(t.tripCode) = lower(cast(:tripCode as String)))
              and (:routeId is null or t.route.id = :routeId)
              and (:vehicleId is null or t.vehicle.id = :vehicleId)
              and (cast(:status as String) is null or t.status = :status)
              and (cast(:departureFrom as String) is null or t.departureAt >= :departureFrom)
              and (cast(:departureTo as String) is null or t.departureAt < :departureTo)
            """)
    Page<TripResponse> searchTrips(
            @Param("tripCode") String tripCode,
            @Param("routeId") UUID routeId,
            @Param("vehicleId") UUID vehicleId,
            @Param("status") TripStatus status,
            @Param("departureFrom") OffsetDateTime departureFrom,
            @Param("departureTo") OffsetDateTime departureTo,
            Pageable pageable
    );

    boolean existsByRoute_Id(UUID routeId);
}
