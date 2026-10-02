package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.vehicle.*;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import dev.sondank.projectbackend.service.VehicleService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    @Autowired
    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @ApiResponse(responseCode = "200", description = "Retrieved successfully")
    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponse> getVehicleById(@PathVariable UUID id) {
        VehicleResponse vehicle = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(vehicle);
    }

    @ApiResponse(responseCode = "200", description = "Retrieved successfully")
    @GetMapping("/{vehicleId}/sections")
    public ResponseEntity<SectionsResponse> getVehicleSections(
            @PathVariable UUID vehicleId,
            @ParameterObject @PageableDefault(size = 20, sort = "displayOrder") Pageable pageable
    ) {
        SectionsResponse response = vehicleService.getVehicleSections(vehicleId, pageable);
        return ResponseEntity.ok(response);
    }

    @ApiResponse(responseCode = "200", description = "Retrieved successfully")
    @GetMapping
    public ResponseEntity<Page<VehicleResponse>> getVehicles(
            @RequestParam(required = false) VehicleStatus status,
            @RequestParam(required = false) VehicleType vehicleType,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String keyword,
            @ParameterObject @PageableDefault(size = 20, sort = "code") Pageable pageable
    ) {
        Page<VehicleResponse> vehicles =
                vehicleService.getAllVehicles(status, vehicleType, keyword, code, pageable);

        return ResponseEntity.ok(vehicles);
    }

    @ApiResponse(responseCode = "201", description = "Created successfully")
    @PostMapping
    public ResponseEntity<VehicleResponse> createVehicle(@Valid @RequestBody VehicleCreateRequest request) {
        VehicleResponse vehicle = vehicleService.createVehicle(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicle);
    }

    @ApiResponse(responseCode = "204", description = "Deleted successfully")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicleById(@PathVariable UUID id) {
        vehicleService.deleteVehicleById(id);
        return ResponseEntity.noContent().build();
    }

    @ApiResponse(responseCode = "204", description = "Deleted successfully")
    @DeleteMapping(params = "code")
    public ResponseEntity<Void> deleteVehicleByCode(@RequestParam String code) {
        vehicleService.deleteVehicleByCode(code);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VehicleResponse> updateVehicle(
            @PathVariable UUID id,
            @Valid @RequestBody VehicleUpdateRequest request
    ) {
        VehicleResponse vehicle = vehicleService.updateVehicleById(id, request);
        return ResponseEntity.ok(vehicle);
    }

    @ApiResponse(responseCode ="201", description = "Created successfully")
    @PostMapping("/{vehicleId}/sections")
    public ResponseEntity<VehicleSectionResponse> createVehicleSection(
            @PathVariable UUID vehicleId,
            @Valid @RequestBody SectionCreateRequest request
    ) {
        VehicleSectionResponse vehicleSection = vehicleService.createVehicleSection(vehicleId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleSection);
    }

}
