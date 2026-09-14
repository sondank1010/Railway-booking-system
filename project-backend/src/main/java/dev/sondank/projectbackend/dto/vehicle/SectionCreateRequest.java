package dev.sondank.projectbackend.dto.vehicle;

import dev.sondank.projectbackend.model.enums.VehicleSectionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Request body for creating a section under a vehicle")
public record SectionCreateRequest(
        @Schema(description = "Section code", example = "C01")
        @NotBlank(message = "Section code must not be blank")
        @Size(max = 30, message = "Section code must not exceed 30 characters")
        String code,

        @Schema(description = "Section name", example = "Cabin 01")
        @NotBlank(message = "Section name must not be blank")
        @Size(max = 100, message = "Section name must not exceed 100 characters")
        String name,

        @Schema(description = "Section display order inside the vehicle", example = "1")
        @NotNull(message = "Display order is required")
        Integer displayOrder,

        @Schema(description = "Section type. Defaults to CABIN when omitted", example = "CABIN")
        VehicleSectionType sectionType
) {
    public SectionCreateRequest {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }
        if (sectionType == null) {
            sectionType = VehicleSectionType.CABIN;
        }
    }
}
