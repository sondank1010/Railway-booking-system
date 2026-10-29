package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.station.StationCreateRequest;
import dev.sondank.projectbackend.dto.station.StationResponse;
import dev.sondank.projectbackend.dto.station.StationUpdateRequest;
import dev.sondank.projectbackend.mapper.StationMapper;
import dev.sondank.projectbackend.model.Station;
import dev.sondank.projectbackend.repository.StationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StationService {
    private static final Set<String> STATION_SORT_FIELDS = Set.of(
            "id", "code", "name", "stationType", "address", "city", "isActive", "createdAt", "updatedAt"
    );

    private final StationRepository stationRepository;
    private final StationMapper stationMapper;

    @Transactional(readOnly = true)
    public Page<StationResponse> getAllStations(
            String keyword,
            String city,
            Boolean status,
            String code,
            Pageable pageable
    ) {
        Pageable validatedPageable = validateSort(pageable);
        return stationRepository.searchStations(
                normalize(keyword), normalize(city), status, normalize(code), validatedPageable
        );
    }

    private Pageable validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!STATION_SORT_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid sort field '%s'. Allowed values: %s".formatted(
                                order.getProperty(), String.join(", ", STATION_SORT_FIELDS)
                        )
                );
            }
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public StationResponse createStation(StationCreateRequest request) {
        if(stationRepository.existsByCode(request.code())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Station code already exists");
        }

        Instant now = Instant.now();
        //Mapper se tao 1 station moi neu no anh xa tu request sang bien station (object moi)
        Station station = stationMapper.toStation(request);
        station.setCreatedAt(now);
        station.setUpdatedAt(now);

        Station updatedStation = stationRepository.save(station);

        return stationMapper.toStationResponseDTO(updatedStation);
    }

    @Transactional(readOnly = true)
    public StationResponse getStationById(UUID id)  {
        Station station = stationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Station not found"));

        return (stationMapper.toStationResponseDTO(station));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public StationResponse updateStationById(UUID id, StationUpdateRequest request) {
        Station station = stationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Station not found"));

        //Neu code gui len khong null va ko trung voi code cu
        if(request.code() != null && !request.code().equals(station.getCode())) {
            //Khong bi trung voi 1 cai khac
            if(stationRepository.existsByCode(request.code())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Station code already exists");
            }
            station.setCode(request.code());
        }

        if (request.name() != null) {
            station.setName(request.name());
        }

        if(request.stationType() != null) {
            station.setStationType(request.stationType());
        }

        if(request.address() != null) {
            station.setAddress(request.address());
        }

        if(request.city() != null) {
            station.setCity(request.city());
        }

        if(request.isActive() != null) {
            station.setIsActive(request.isActive());
        }

        station.setUpdatedAt(Instant.now());
        Station updatedStation = stationRepository.save(station);
        return stationMapper.toStationResponseDTO(updatedStation);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteStationById(UUID id) {
        Station station = stationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Station not found"));

        try {
            stationRepository.delete(station);
            stationRepository.flush();
        } catch(DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Station is in use", e);
        }
    }

}
