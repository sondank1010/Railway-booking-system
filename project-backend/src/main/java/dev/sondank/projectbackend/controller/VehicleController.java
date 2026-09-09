package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.vehicle.VehicleCreateRequestDTO;
import dev.sondank.projectbackend.dto.vehicle.VehicleResponseDTO;
import dev.sondank.projectbackend.dto.vehicle.VehicleUpdateRequestDTO;
import dev.sondank.projectbackend.service.VehicleService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    @Autowired
    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponseDTO> getVehicleById(@PathVariable UUID id) {
        VehicleResponseDTO vehicle = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(vehicle);
    }

    @GetMapping("/by-code")
    public ResponseEntity<VehicleResponseDTO> getVehicleByCode(@RequestParam String code) {
        VehicleResponseDTO vehicle = vehicleService.getVehicleByCode(code);
        return ResponseEntity.ok(vehicle);
    }

    @GetMapping("/")
    public ResponseEntity<List<VehicleResponseDTO>> getVehicles() {
        List<VehicleResponseDTO> vehicles =  vehicleService.getAllVehicles();
        return ResponseEntity.ok(vehicles);
    }

    @ApiResponse(responseCode = "201", description = "Created successfully")
    @PostMapping("/")
    public ResponseEntity<VehicleResponseDTO> createVehicle(@Valid @RequestBody VehicleCreateRequestDTO request) {
        VehicleResponseDTO vehicle = vehicleService.createVehicle(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicle);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicle(@PathVariable UUID id) {
        vehicleService.deleteVehicleById(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/by-code")
    public ResponseEntity<Void> deleteVehicleByCode(@RequestParam String code) {
        vehicleService.deleteVehicleByCode(code);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VehicleResponseDTO> updateVehicle(
            @PathVariable UUID id,
            @Valid @RequestBody VehicleUpdateRequestDTO request
    ) {
        VehicleResponseDTO vehicle = vehicleService.updateVehicleById(id, request);
        return ResponseEntity.ok(vehicle);
    }

}
