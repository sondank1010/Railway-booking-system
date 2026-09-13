package dev.sondank.projectbackend.dto.vehiclesection;

import dev.sondank.projectbackend.model.enums.VehicleSectionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Dữ liệu yêu cầu tạo mới khoang/tầng/toa thuộc phương tiện")
public record VehicleSectionCreateRequest(
        @Schema(description = "ID phương tiện chứa section", example = "a49590c6-bb6b-4fcc-8e41-675c19c946a3")
        @NotNull(message = "Vehicle id is required")
        UUID vehicleId,

        @Schema(description = "Mã section", example = "C01")
        @NotBlank(message = "Section code must not be blank")
        @Size(max = 30, message = "Section code must not exceed 30 characters")
        String code,

        @Schema(description = "Tên section", example = "Cabin 01")
        @NotBlank(message = "Section name must not be blank")
        @Size(max = 100, message = "Section name must not exceed 100 characters")
        String name,

        @Schema(description = "Thứ tự hiển thị của section", example = "1")
        @NotNull(message = "Display order is required")
        Integer displayOrder,

        @Schema(description = "Loại section. Nếu không truyền, mặc định là CABIN", example = "CABIN")
        VehicleSectionType sectionType
) {
    public VehicleSectionCreateRequest {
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
