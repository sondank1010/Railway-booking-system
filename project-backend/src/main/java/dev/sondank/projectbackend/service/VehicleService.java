package dev.sondank.projectbackend.service;

import dev.sondank.projectbackend.dto.vehicle.VehicleCreateRequestDTO;
import dev.sondank.projectbackend.dto.vehicle.VehicleResponseDTO;
import dev.sondank.projectbackend.dto.vehicle.VehicleUpdateRequestDTO;
import dev.sondank.projectbackend.mapper.VehicleMapper;
import dev.sondank.projectbackend.model.Vehicle;
import dev.sondank.projectbackend.repository.VehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;

    private final VehicleMapper vehicleMapper;

    @Autowired
    public VehicleService(VehicleRepository vehicleRepository,  VehicleMapper vehicleMapper) {
        this.vehicleRepository = vehicleRepository;
        this.vehicleMapper = vehicleMapper;
    }

    public VehicleResponseDTO getVehicleById(UUID id)  {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        return (vehicleMapper.toVehicleResponseDTO(vehicle));
    }

    public List<VehicleResponseDTO> getAllVehicles() {
        List<Vehicle> vehicles = vehicleRepository.findAll();
        return vehicleMapper.toVehicleResponseDTOs(vehicles);
    }

    public VehicleResponseDTO getVehicleByCode(String code) {
        Vehicle vehicle = vehicleRepository.findByCode(code)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        return (vehicleMapper.toVehicleResponseDTO(vehicle));
    }

    @Transactional
    public void deleteVehicleById(UUID id) {
        if (!vehicleRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found");
        }

        try {
            vehicleRepository.deleteById(id);
            vehicleRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new  ResponseStatusException(HttpStatus.CONFLICT, "Vehicle is already in use");
        }

    }

    @Transactional
    public void deleteVehicleByCode(String  code) {
        if(!vehicleRepository.existsByCode(code)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found");
        }

        try {
            vehicleRepository.deleteByCode(code);
            vehicleRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new  ResponseStatusException(HttpStatus.CONFLICT, "Vehicle is already in use");
        }
    }

    @Transactional
    public VehicleResponseDTO createVehicle(VehicleCreateRequestDTO request) {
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
    public VehicleResponseDTO updateVehicleById(UUID id, VehicleUpdateRequestDTO request) {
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

}
