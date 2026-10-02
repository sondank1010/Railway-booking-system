package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.station.StationCreateRequest;
import dev.sondank.projectbackend.dto.station.StationResponse;
import dev.sondank.projectbackend.model.Station;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface StationMapper {

    StationResponse toStationResponseDTO(Station station);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Station toStation(StationCreateRequest request);
}
