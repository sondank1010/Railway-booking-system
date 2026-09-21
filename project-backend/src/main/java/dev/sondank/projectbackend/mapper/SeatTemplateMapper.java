package dev.sondank.projectbackend.mapper;


import dev.sondank.projectbackend.dto.seattemplate.SeatTemplateResponse;
import dev.sondank.projectbackend.dto.vehiclesection.SeatCreateRequest;
import dev.sondank.projectbackend.dto.vehiclesection.SeatResponse;
import dev.sondank.projectbackend.model.SeatTemplate;
import dev.sondank.projectbackend.model.VehicleSection;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SeatTemplateMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "section", source = "vehicleSection")
    @Mapping(target = "active", source = "request.isActive")
    SeatTemplate toSeatTemplate(
            SeatCreateRequest request,
            VehicleSection vehicleSection
    );

    @Mapping(target = "sectionId", source = "section.id")
    @Mapping(target = "active", source = "active")
    SeatResponse toSeatResponse(SeatTemplate seatTemplate);

    @Mapping(target = "sectionId", source = "section.id")
    SeatTemplateResponse toSeatTemplateResponse(SeatTemplate seat);
}
