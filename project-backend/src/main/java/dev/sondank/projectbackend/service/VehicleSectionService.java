package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionCreateRequest;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionUpdateRequest;
import dev.sondank.projectbackend.mapper.VehicleSectionMapper;
import dev.sondank.projectbackend.model.Vehicle;
import dev.sondank.projectbackend.model.VehicleSection;
import dev.sondank.projectbackend.repository.VehicleRepository;
import dev.sondank.projectbackend.repository.VehicleSectionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class VehicleSectionService {
    private final VehicleSectionRepository vehicleSectionRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleSectionMapper vehicleSectionMapper;

    @Autowired
    public VehicleSectionService(VehicleSectionRepository vehicleSectionRepository, VehicleRepository vehicleRepository, VehicleSectionMapper vehicleSectionMapper) {
        this.vehicleSectionRepository = vehicleSectionRepository;
        this.vehicleRepository = vehicleRepository;
        this.vehicleSectionMapper = vehicleSectionMapper;
    }


    public VehicleSectionResponse getVehicleSectionById(UUID id){
        VehicleSection vehicleSection = vehicleSectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle section not found"));

        return (vehicleSectionMapper.toVehicleSectionResponseDTO(vehicleSection));
    }

    @Transactional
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
    public VehicleSectionResponse createVehicleSection(VehicleSectionCreateRequest request) {

        // 1. Kiểm tra sự tồn tại của Vehicle chứa Section này
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "The vehicle that contains this section does not exist"
                ));

        // 2. Pre-check trùng vị trí hiển thị (Fast-fail cho trải nghiệm người dùng)
        boolean existed = vehicleSectionRepository.existsByVehicle_IdAndDisplayOrder(
                request.vehicleId(),
                request.displayOrder()
        );

        if (existed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This section position (display order) on this vehicle is already taken."
            );
        }

        // 3. Map DTO sang Entity và GÁN RELATIONSHIP (Fix Bug thiếu setVehicle)
        VehicleSection vehicleSection = vehicleSectionMapper.toVehicleSection(request);
        vehicleSection.setVehicle(vehicle); //set vehicle rieng vi trong dto request la uuid cua vehicle

        // 4. Save + flush để DB kích hoạt Unique Constraint ngay trong transaction (Xử lý Race Condition)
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


}

