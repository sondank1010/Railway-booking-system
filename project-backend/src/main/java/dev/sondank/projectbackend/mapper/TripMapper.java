package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.trip.TripCreateRequest;
import dev.sondank.projectbackend.dto.trip.TripResponse;
import dev.sondank.projectbackend.model.Trip;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TripMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "route", ignore = true)
    @Mapping(target = "vehicle", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "stops", ignore = true)
    @Mapping(target = "seats", ignore = true)
    @Mapping(target = "fares", ignore = true)
    @Mapping(target = "tickets", ignore = true)
    Trip toTrip(TripCreateRequest request);

    @Mapping(target = "routeId", source = "route.id")
    @Mapping(target = "vehicleId", source = "vehicle.id")
    TripResponse toTripResponseDTO(Trip trip);
}
