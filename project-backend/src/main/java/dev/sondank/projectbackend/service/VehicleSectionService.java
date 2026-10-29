package dev.sondank.projectbackend.service;


import org.springframework.security.access.prepost.PreAuthorize;

import dev.sondank.projectbackend.dto.vehiclesection.SeatCreateRequest;
import dev.sondank.projectbackend.dto.vehiclesection.SeatResponse;
import dev.sondank.projectbackend.dto.vehiclesection.SeatsResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionUpdateRequest;
import dev.sondank.projectbackend.mapper.SeatTemplateMapper;
import dev.sondank.projectbackend.mapper.VehicleSectionMapper;
import dev.sondank.projectbackend.model.SeatTemplate;
import dev.sondank.projectbackend.model.VehicleSection;
import dev.sondank.projectbackend.model.enums.SeatType;
import dev.sondank.projectbackend.repository.SeatTemplateRepository;
import dev.sondank.projectbackend.repository.VehicleSectionRepository;
import jakarta.validation.Valid;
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

import java.util.UUID;
import java.util.Set;

@Service
public class VehicleSectionService {
    private static final Set<String> SEAT_SORT_FIELDS = Set.of(
            "id", "seatLabel", "seatClass", "seatType", "rowNumber", "columnNumber", "active"
    );

    private final VehicleSectionRepository vehicleSectionRepository;
    private final VehicleSectionMapper vehicleSectionMapper;
    private final SeatTemplateRepository seatTemplateRepository;
    private final SeatTemplateMapper seatTemplateMapper;

    @Autowired
    public VehicleSectionService(VehicleSectionRepository vehicleSectionRepository,
                                 VehicleSectionMapper vehicleSectionMapper,
                                 SeatTemplateRepository seatTemplateRepository,
                                 SeatTemplateMapper seatTemplateMapper) {
        this.vehicleSectionRepository = vehicleSectionRepository;
        this.vehicleSectionMapper = vehicleSectionMapper;
        this.seatTemplateRepository = seatTemplateRepository;
        this.seatTemplateMapper = seatTemplateMapper;
    }


    @Transactional(readOnly = true)
    public VehicleSectionResponse getVehicleSectionById(UUID id){
        VehicleSection vehicleSection = vehicleSectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle section not found"));

        return (vehicleSectionMapper.toVehicleSectionResponseDTO(vehicleSection));
    }

    @Transactional(readOnly = true)
    public SeatsResponse getSeatsInVehicleSection(
            UUID sectionId,
            String seatLabel,
            String seatClass,
            Boolean active,
            SeatType seatType,
            Pageable pageable
    ) {
        VehicleSection section = vehicleSectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle section not found"));

        Pageable validatedPageable = validateSeatSort(pageable);
        Page<SeatResponse> seats = seatTemplateRepository
                .findSeatsInSection(sectionId, seatLabel, seatClass, active, seatType, validatedPageable);

        return new SeatsResponse(vehicleSectionMapper.toVehicleSectionResponseDTO(section), seats);
    }

    private Pageable validateSeatSort(Pageable pageable) {
        if (pageable.isUnpaged() || pageable.getSort().isUnsorted()) {
            return pageable;
        }

        for (Sort.Order order : pageable.getSort()) {
            if (!SEAT_SORT_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid sort field '%s'. Allowed values: %s".formatted(
                                order.getProperty(), String.join(", ", SEAT_SORT_FIELDS)
                        )
                );
            }
        }

        Sort entitySort = Sort.by(pageable.getSort().stream()
                .map(order -> order.getProperty().equals("active")
                        ? order.withProperty("isActive")
                        : order)
                .toList());
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), entitySort);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteVehicleSectionById(UUID id) {
        VehicleSection vehicleSection = vehicleSectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found"));
        try {
            vehicleSectionRepository.delete(vehicleSection);
            vehicleSectionRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle section is already in use");
        }
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleSectionResponse updateVehicleSectionById(UUID id, VehicleSectionUpdateRequest request) {
        VehicleSection vehicleSection = vehicleSectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found"));

        if (request.code() != null) {
            vehicleSection.setCode(request.code());
        }
        if (request.name() != null) {
            vehicleSection.setName(request.name());
        }
        if (request.sectionType() != null) {
            vehicleSection.setSectionType(request.sectionType());
        }
        if (request.displayOrder() != null) {
            vehicleSection.setDisplayOrder(request.displayOrder());
        }


        return vehicleSectionMapper.toVehicleSectionResponseDTO(vehicleSection);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public SeatResponse createSeatInVehicleSection(UUID sectionId, @Valid SeatCreateRequest request) {
        VehicleSection vehicleSection = vehicleSectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle section not found"));

        //check constraint trung label tren 1 section

        boolean existed = seatTemplateRepository.existsBySection_IdAndSeatLabel(sectionId, request.seatLabel());

        if(existed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This seat already exists in this vehicle section"
            );
        }

        SeatTemplate seatTemplate = seatTemplateMapper.toSeatTemplate(request, vehicleSection);
        seatTemplate.setSection(vehicleSection);

        try {
            seatTemplateRepository.save(seatTemplate);
            seatTemplateRepository.flush();
            return seatTemplateMapper.toSeatResponse(seatTemplate);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This seat already exists in this vehicle section"
            );
        }

    }

}

