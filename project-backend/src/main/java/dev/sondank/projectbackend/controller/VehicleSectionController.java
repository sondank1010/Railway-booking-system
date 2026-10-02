package dev.sondank.projectbackend.controller;

import dev.sondank.projectbackend.dto.vehiclesection.SeatCreateRequest;
import dev.sondank.projectbackend.dto.vehiclesection.SeatResponse;
import dev.sondank.projectbackend.dto.vehiclesection.SeatsResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionResponse;
import dev.sondank.projectbackend.dto.vehiclesection.VehicleSectionUpdateRequest;
import dev.sondank.projectbackend.model.enums.SeatType;
import dev.sondank.projectbackend.service.VehicleSectionService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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

    @PostMapping("{sectionId}/seats")
    public ResponseEntity<SeatResponse> createSeatInVehicleSection(@PathVariable UUID sectionId,
                                                                   @Valid @RequestBody SeatCreateRequest request) {
        SeatResponse seatResponse = vehicleSectionService.createSeatInVehicleSection(sectionId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(seatResponse);
    }

    @ApiResponse(responseCode = "200", description = "Retrieved successfully")
    @GetMapping("/{sectionId}/seats")
    public ResponseEntity<SeatsResponse> getSeatsInVehicleSection(
            @PathVariable UUID sectionId,
            @RequestParam(required = false) String seatLabel,
            @RequestParam(required = false) String seatClass,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) SeatType seatType,
            @ParameterObject @PageableDefault(size = 20, sort = {"rowNumber", "columnNumber", "id"}) Pageable pageable
    ) {
        return ResponseEntity.ok(vehicleSectionService.getSeatsInVehicleSection(sectionId,seatLabel, seatClass, active, seatType, pageable));
    }
}
