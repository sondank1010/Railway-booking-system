package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    boolean existsByCode(String code);

    Optional<Vehicle> findByCode(String code);

    void deleteByCode(String code);
}
