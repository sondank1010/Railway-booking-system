package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.RouteStop;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RouteStopRepository extends JpaRepository<RouteStop, UUID> {
    @Modifying
    @Query("""
    delete from RouteStop rs
    where rs.route.id = :routeId
""")
    void deleteAllByRouteId(UUID routeId);

    List<RouteStop> findAllByRoute_IdOrderByStopSequenceAsc(UUID routeId);
}
