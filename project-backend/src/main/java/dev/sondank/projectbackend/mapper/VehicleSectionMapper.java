package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.vehicle.SectionCreateRequest;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.model.VehicleSection;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VehicleSectionMapper {
    @Mapping(target = "vehicleId", source = "vehicle.id")
    VehicleSectionResponse toVehicleSectionResponseDTO(VehicleSection vehicleSection);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "vehicle", ignore = true)
    @Mapping(target = "seatTemplates", ignore = true)
    VehicleSection toVehicleSection(SectionCreateRequest request);
}
