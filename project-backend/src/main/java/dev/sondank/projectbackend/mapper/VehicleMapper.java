package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.vehicle.VehicleCreateRequestDTO;
import dev.sondank.projectbackend.dto.vehicle.VehicleResponseDTO;
import dev.sondank.projectbackend.model.Vehicle;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface VehicleMapper {

    VehicleResponseDTO toVehicleResponseDTO(Vehicle vehicle);

    List<VehicleResponseDTO> toVehicleResponseDTOs(List<Vehicle> vehicles);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "sections", ignore = true)
    @Mapping(target = "trips", ignore = true)
    Vehicle toVehicle(VehicleCreateRequestDTO request);
}
