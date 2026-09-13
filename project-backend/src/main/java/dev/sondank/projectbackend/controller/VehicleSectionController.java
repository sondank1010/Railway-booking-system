package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionCreateRequest;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionUpdateRequest;
import dev.sondank.projectbackend.service.VehicleSectionService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicle-sections")
public class VehicleSectionController {

    private final VehicleSectionService vehicleSectionService;

    @Autowired
    public VehicleSectionController(VehicleSectionService vehicleSectionService) {
        this.vehicleSectionService = vehicleSectionService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleSectionResponse> getVehicleSectionById(@PathVariable UUID id) {
        VehicleSectionResponse vehicleSection = vehicleSectionService.getVehicleSectionById(id);
        return ResponseEntity.ok(vehicleSection);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicleSectionById(@PathVariable UUID id) {
        vehicleSectionService.deleteVehicleSectionById(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VehicleSectionResponse> updateVehicleSectionById(
            @PathVariable UUID id
            , @Valid @RequestBody VehicleSectionUpdateRequest request) {

        VehicleSectionResponse vehicleSection  = vehicleSectionService.updateVehicleSectionById(id, request);
        return ResponseEntity.ok(vehicleSection);
    }

    @ApiResponse(responseCode ="201", description = "Created successfully")
    @PostMapping
    public ResponseEntity<VehicleSectionResponse> createVehicleSection(@Valid @RequestBody VehicleSectionCreateRequest request) {
        VehicleSectionResponse vehicleSection = vehicleSectionService.createVehicleSection(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleSection);
    }
}
