package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.route.RouteCreateRequest;
import dev.sondank.projectbackend.dto.route.RouteDetailResponse;
import dev.sondank.projectbackend.dto.route.RouteResponse;
import dev.sondank.projectbackend.dto.route.RouteStopResponse;
import dev.sondank.projectbackend.model.Route;
import dev.sondank.projectbackend.model.RouteStop;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface RouteMapper {


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "isActive", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "stops", ignore = true)
    @Mapping(target = "trips", ignore = true)
    Route toEntity(RouteCreateRequest request);


    RouteDetailResponse toDetailDto(Route route);

    RouteStopResponse toStopDto(RouteStop routeStop);

    RouteResponse toDto(Route route);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    Route partialUpdate(RouteResponse routeResponse, @MappingTarget Route route);
}
