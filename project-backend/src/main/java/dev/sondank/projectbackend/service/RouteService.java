package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.route.*;
import dev.sondank.projectbackend.mapper.RouteMapper;
import dev.sondank.projectbackend.model.Route;
import dev.sondank.projectbackend.model.RouteStop;
import dev.sondank.projectbackend.model.Station;
import dev.sondank.projectbackend.repository.RouteRepository;
import dev.sondank.projectbackend.repository.RouteStopRepository;
import dev.sondank.projectbackend.repository.StationRepository;
import dev.sondank.projectbackend.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RouteService {
    private final RouteMapper routeMapper;
    private final RouteRepository routeRepository;
    private final StationRepository stationRepository;
    private final RouteStopRepository routeStopRepository;
    private final TripRepository tripRepository;

    @Transactional(readOnly = true)
    public List<RouteResponse> getAllRoutes(String code, Boolean isActive) {
        return routeRepository.findAll()
                .stream()
                .filter(route -> code == null || route.getCode().equalsIgnoreCase(code))
                .filter(route -> isActive == null || route.getIsActive().equals(isActive))
                .map(routeMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public RouteDetailResponse getRouteById(UUID id) {
        Route route = routeRepository.findDetailById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Route not found"
                ));

        return routeMapper.toDetailDto(route);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RouteDetailResponse createRoute(RouteCreateRequest request) {
        if (routeRepository.existsByCode(request.code())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Route code already exists"
            );
        }

        //SET -> TRANH TRUNG STOP
        Set<Integer> sequences = request.stops().stream()
                .map(RouteStopCreateRequest::stopSequence)
                .collect(Collectors.toSet());

        if (sequences.size() != request.stops().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "stopSequence must be unique within a route"
            );
        }

        Set<UUID> stationIds = request.stops().stream()
                .map(RouteStopCreateRequest::stationId)
                .collect(Collectors.toSet());

        Map<UUID, Station> stationsById = stationRepository.findAllById(stationIds)
                .stream()
                .collect(Collectors.toMap(Station::getId, Function.identity()));

        if (stationsById.size() != stationIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more stations do not exist"
            );
        }

        Instant now = Instant.now();

        Route route = routeMapper.toEntity(request);
//        route.setCode(request.code().trim());
//        route.setName(request.name().trim());
//        route.setTransportType(request.transportType());
//        route.setDescription(request.description());
        route.setIsActive(true);
        route.setCreatedAt(now);
        route.setUpdatedAt(now);

        Route savedRoute = routeRepository.save(route);

        List<RouteStop> stops = buildRouteStops(
                savedRoute,
                request.stops(),
                stationsById
        );

        routeStopRepository.saveAll(stops);

        // Để response có thể map ngay, không cần query lại.
        savedRoute.setStops(stops);

        return routeMapper.toDetailDto(savedRoute);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RouteResponse updateRoute(UUID routeId, RouteUpdateRequest request) {
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Route not found"
                ));

        if (request.code() != null && !request.code().equals(route.getCode())) {
            if (routeRepository.existsByCodeAndIdNot(request.code(), routeId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Route code already exists"
                );
            }
            route.setCode(request.code());
        }

        if (request.name() != null) {
            route.setName(request.name());
        }

        if (request.description() != null) {
            route.setDescription(request.description());
        }

        if (request.isActive() != null) {
            route.setIsActive(request.isActive());
        }

        route.setUpdatedAt(Instant.now());

        return routeMapper.toDto(route);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteRoute(UUID routeId) {
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Route not found"
                ));

        if (tripRepository.existsByRoute_Id(routeId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Route cannot be deleted because it already has trips. "
            );
        }

        // RouteStop đang giữ foreign key đến Route, nên phải xóa trước.
        routeStopRepository.deleteAllByRouteId(routeId);
        routeRepository.delete(route);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RouteDetailResponse replaceStops(
            UUID routeId,
            RouteStopsReplaceRequest request
    ) {
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Route not found"
                ));

        // Tách phần này từ createRoute để tái sử dụng:
        // - validate stopSequence không trùng
        // - findAllById(stationIds): chỉ một query
        // - xác nhận đủ tất cả station
        Map<UUID, Station> stationsById = validateAndFindStations(request.stops());

        routeStopRepository.deleteAllByRouteId(routeId);
        routeStopRepository.flush(); // tránh va chạm unique(route_id, stop_sequence)

        List<RouteStop> newStops = buildRouteStops(
                route,
                request.stops(),
                stationsById
        );

        routeStopRepository.saveAll(newStops);
        route.setStops(newStops);
        route.setUpdatedAt(Instant.now());

        return routeMapper.toDetailDto(route);
    }

    private Map<UUID, Station> validateAndFindStations(
            List<RouteStopCreateRequest> stops
    ) {
        Set<Integer> sequences = stops.stream()
                .map(RouteStopCreateRequest::stopSequence)
                .collect(Collectors.toSet());

        if (sequences.size() != stops.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "stopSequence must be unique within a route"
            );
        }

        Set<UUID> stationIds = stops.stream()
                .map(RouteStopCreateRequest::stationId)
                .collect(Collectors.toSet());

        Map<UUID, Station> stationsById = stationRepository.findAllById(stationIds)
                .stream()
                .collect(Collectors.toMap(Station::getId, Function.identity()));

        if (stationsById.size() != stationIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more stations do not exist"
            );
        }

        return stationsById;
    }

    private List<RouteStop> buildRouteStops(
            Route route,
            List<RouteStopCreateRequest> stopRequests,
            Map<UUID, Station> stationsById
    ) {
        return stopRequests.stream()
                .map(stopRequest -> {
                    RouteStop stop = new RouteStop();
                    stop.setRoute(route);
                    stop.setStation(stationsById.get(stopRequest.stationId()));
                    stop.setStopSequence(stopRequest.stopSequence());
                    return stop;
                })
                .toList();
    }


}
