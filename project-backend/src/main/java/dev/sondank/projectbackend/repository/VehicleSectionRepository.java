package dev.sondank.projectbackend.repository;

import dev.sondank.projectbackend.model.VehicleSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface VehicleSectionRepository extends JpaRepository<VehicleSection, UUID> {
    boolean existsByVehicle_IdAndDisplayOrder(UUID vehicleId, Integer displayOrder);
}
