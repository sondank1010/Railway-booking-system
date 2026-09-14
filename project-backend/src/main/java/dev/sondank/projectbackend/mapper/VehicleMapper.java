package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.vehicle.VehicleCreateRequest;
import dev.sondank.projectbackend.dto.vehicle.VehicleResponse;
import dev.sondank.projectbackend.model.Vehicle;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface VehicleMapper {

    @Mapping(target = "sections", ignore = true)
    VehicleResponse toVehicleResponseDTO(Vehicle vehicle);

    List<VehicleResponse> toVehicleResponseDTOs(List<Vehicle> vehicles);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "sections", ignore = true)
    @Mapping(target = "trips", ignore = true)
    Vehicle toVehicle(VehicleCreateRequest request);
}
