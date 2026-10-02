package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Route;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface RouteRepository extends JpaRepository<Route, UUID> {

    @Query("""
    select distinct r
    from Route r
    left join fetch r.stops rs
    left join fetch rs.station
    where r.id = :routeId
    order by rs.stopSequence asc
""")
    Optional<Route> findDetailById(UUID routeId);

    boolean existsByCodeAndIdNot(String code, UUID id);


    boolean existsByCode(@NotBlank(message = "Route code must not be blank") @Size(max = 30, message = "Route code must not exceed 50 characters") String code);
}
