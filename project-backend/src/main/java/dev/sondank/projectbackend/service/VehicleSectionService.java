package dev.sondank.projectbackend.service;


import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionUpdateRequest;
import dev.sondank.projectbackend.mapper.VehicleSectionMapper;
import dev.sondank.projectbackend.model.VehicleSection;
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
    private final VehicleSectionMapper vehicleSectionMapper;

    @Autowired
    public VehicleSectionService(VehicleSectionRepository vehicleSectionRepository, VehicleSectionMapper vehicleSectionMapper) {
        this.vehicleSectionRepository = vehicleSectionRepository;
        this.vehicleSectionMapper = vehicleSectionMapper;
    }


    @Transactional(readOnly = true)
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




}

