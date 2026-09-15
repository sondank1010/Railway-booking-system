package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionUpdateRequest;
import dev.sondank.projectbackend.service.VehicleSectionService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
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

    @ApiResponse(responseCode = "200", description = "Retrieved successfully")
    @GetMapping("/{id}")
    public ResponseEntity<VehicleSectionResponse> getVehicleSectionById(@PathVariable UUID id) {
        VehicleSectionResponse vehicleSection = vehicleSectionService.getVehicleSectionById(id);
        return ResponseEntity.ok(vehicleSection);
    }

    @ApiResponse(responseCode = "204", description = "Deleted successfully")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicleSectionById(@PathVariable UUID id) {
        vehicleSectionService.deleteVehicleSectionById(id);
        return ResponseEntity.noContent().build();
    }

    @ApiResponse(responseCode = "200", description = "Updated successfully")
    @PatchMapping("/{id}")
    public ResponseEntity<VehicleSectionResponse> updateVehicleSectionById(
            @PathVariable UUID id
            , @Valid @RequestBody VehicleSectionUpdateRequest request) {

        VehicleSectionResponse vehicleSection  = vehicleSectionService.updateVehicleSectionById(id, request);
        return ResponseEntity.ok(vehicleSection);
    }
}
