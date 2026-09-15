package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Vehicle;
import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    boolean existsByCode(String code);

    Optional<Vehicle> findByCode(String code);

    @Query("""
    select v
    from Vehicle v
    where (cast(:status as String) is null or v.status = :status)
      and (cast(:vehicleType as String) is null or v.vehicleType = :vehicleType)
""")
    Page<Vehicle> searchVehicles(
            @Param("status") VehicleStatus status,
            @Param("vehicleType") VehicleType vehicleType,
            Pageable pageable
    );

    @Query("""
    select v
    from Vehicle v
    where (cast(:status as String) is null or v.status = :status)
      and (cast(:vehicleType as String) is null or v.vehicleType = :vehicleType)
      and (
          lower(v.code) like concat('%', :keyword, '%')
          or lower(v.name) like concat('%', :keyword, '%')
          or lower(v.operator) like concat('%', :keyword, '%')
      )
""")
    Page<Vehicle> searchVehiclesByKeyword(
            @Param("status") VehicleStatus status,
            @Param("vehicleType") VehicleType vehicleType,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
