package dev.sondank.projectbackend.service;

import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.vehicle.*;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.mapper.VehicleMapper;
import dev.sondank.projectbackend.mapper.VehicleSectionMapper;
import dev.sondank.projectbackend.model.Vehicle;
import dev.sondank.projectbackend.model.VehicleSection;
import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import dev.sondank.projectbackend.repository.VehicleRepository;
import dev.sondank.projectbackend.repository.VehicleSectionRepository;
import org.springframework.beans.factory.annotation.Autowired;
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
import java.util.Set;
import java.util.UUID;

@Service
public class VehicleService {

    private static final Set<String> VEHICLE_SORT_FIELDS = Set.of(
            "id",
            "code",
            "name",
            "vehicleType",
            "operator",
            "status",
            "createdAt",
            "updatedAt"
    );

    private static final Set<String> VEHICLE_SECTION_SORT_FIELDS = Set.of(
            "id",
            "code",
            "name",
            "sectionType",
            "displayOrder"
    );

    private final VehicleRepository vehicleRepository;

    private final VehicleMapper vehicleMapper;

    private final VehicleSectionRepository vehicleSectionRepository;

    private final VehicleSectionMapper vehicleSectionMapper;

    @Autowired
    public VehicleService(
            VehicleRepository vehicleRepository,
            VehicleMapper vehicleMapper,
            VehicleSectionRepository vehicleSectionRepository,
            VehicleSectionMapper vehicleSectionMapper
    ) {
        this.vehicleRepository = vehicleRepository;
        this.vehicleMapper = vehicleMapper;
        this.vehicleSectionRepository = vehicleSectionRepository;
        this.vehicleSectionMapper = vehicleSectionMapper;
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicleById(UUID id)  {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        return (vehicleMapper.toVehicleResponseDTO(vehicle));
    }

    @Transactional(readOnly = true)
    public Page<VehicleResponse> getAllVehicles(
            VehicleStatus status,
            VehicleType vehicleType,
            String keyword,
            String code,
            Pageable pageable
    ) {
        String normalizedKeyword = normalizeKeyword(keyword);
        Pageable validatedPageable = validateSort(pageable, VEHICLE_SORT_FIELDS);

        Page<Vehicle> vehicles = normalizedKeyword == null
                ? vehicleRepository.searchVehicles(status, vehicleType, code, validatedPageable)
                : vehicleRepository.searchVehiclesByKeyword(
                        status,
                        vehicleType,
                        code,
                        normalizedKeyword,
                        validatedPageable
                );

        return vehicles.map(vehicleMapper::toVehicleResponseDTO); //Page cua JPA da có map san nên khong cần stream roi moi map
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }

        return keyword.trim().toLowerCase();
    }

    //pagable vi co nhieu section
    @Transactional(readOnly = true)
    public SectionsResponse getVehicleSections(UUID vehicleId, Pageable pageable) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));

        Page<VehicleSectionResponse> sections = vehicleSectionRepository.findByVehicle_Id(
                        vehicleId,
                        validateSort(pageable, VEHICLE_SECTION_SORT_FIELDS)
                )
                .map(vehicleSectionMapper::toVehicleSectionResponseDTO); // method reference thay cho lambda

        return new SectionsResponse(
                vehicleMapper.toVehicleResponseDTO(vehicle),
                sections
        );
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteVehicleById(UUID id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));

        try {
            vehicleRepository.delete(vehicle);
            vehicleRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new  ResponseStatusException(HttpStatus.CONFLICT, "Vehicle is already in use");
        }

    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteVehicleByCode(String code) {
        Vehicle vehicle = vehicleRepository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));

        try {
            vehicleRepository.delete(vehicle);
            vehicleRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new  ResponseStatusException(HttpStatus.CONFLICT, "Vehicle is already in use");
        }
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse createVehicle(VehicleCreateRequest request) {
        if (vehicleRepository.existsByCode(request.code())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle code already exists");
        }

        Instant now = Instant.now();
        Vehicle vehicle = vehicleMapper.toVehicle(request);
        vehicle.setCreatedAt(now);
        vehicle.setUpdatedAt(now);

        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return vehicleMapper.toVehicleResponseDTO(savedVehicle);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse updateVehicleById(UUID id, VehicleUpdateRequest request) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));

        if (request.code() != null && !request.code().equals(vehicle.getCode())) {
            if (vehicleRepository.existsByCode(request.code())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle code already exists");
            }
            vehicle.setCode(request.code());
        }

        if (request.name() != null) {
            vehicle.setName(request.name());
        }

        if (request.vehicleType() != null) {
            vehicle.setVehicleType(request.vehicleType());
        }

        if (request.operator() != null) {
            vehicle.setOperator(request.operator());
        }

        if (request.status() != null) {
            vehicle.setStatus(request.status());
        }

        vehicle.setUpdatedAt(Instant.now());

        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return vehicleMapper.toVehicleResponseDTO(savedVehicle);
    }


    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleSectionResponse createVehicleSection(UUID vehicleId, SectionCreateRequest request) {

        // 1. Check valid vehicle uuid that
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "The vehicle that contains this section does not exist"
                ));

        // 2. Check overlapping displayOrder
        boolean existed = vehicleSectionRepository.existsByVehicle_IdAndDisplayOrder(
                vehicleId,
                request.displayOrder()
        );

        if (existed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This section position (display order) on this vehicle is already created."
            );
        }

        // 3. MAP DTO va gan vehicle
        VehicleSection vehicleSection = vehicleSectionMapper.toVehicleSection(request);
        vehicleSection.setVehicle(vehicle);

        // 4. Save and flush , process race condition, neu ca a va b cung create 1 display order cung 1 luc
        // deu vuot qua if condition, unique constraint o trong vehicleSection
        try {
            VehicleSection saved = vehicleSectionRepository.save(vehicleSection);
            vehicleSectionRepository.flush(); // Bắt buộc flush để đẩy SQL INSERT xuống DB kiểm tra constraint ngay
            return vehicleSectionMapper.toVehicleSectionResponseDTO(saved);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Conflict occurred: Vehicle section with this display order or code already exists."
            );
        }
    }

    private Pageable validateSort(Pageable pageable, Set<String> allowedFields) {
        if (pageable.isUnpaged() || pageable.getSort().isUnsorted()) {
            return pageable;
        }

        for (Sort.Order order : pageable.getSort()) {
            if (!allowedFields.contains(order.getProperty())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid sort field '%s'. Allowed values: %s".formatted(
                                order.getProperty(),
                                String.join(", ", allowedFields)
                        )
                );
            }
        }

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
    }

}
