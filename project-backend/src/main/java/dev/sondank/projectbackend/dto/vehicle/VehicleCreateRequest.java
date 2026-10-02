package dev.sondank.projectbackend.dto.vehicle;


import dev.sondank.projectbackend.model.enums.VehicleStatus;
import dev.sondank.projectbackend.model.enums.VehicleType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Dữ liệu yêu cầu tạo mới phương tiện")
public record VehicleCreateRequest(
        @Schema(description = "Mã định danh phương tiện (duy nhất)", example = "SE1")
        @NotBlank(message = "Vehicle code must not be blank")
        @Size(max = 50, message = "Vehicle code must not exceed 50 characters")
        String code,

        @Schema(description = "Tên phương tiện", example = "Tàu Thống Nhất SE1")
        @NotBlank(message = "Vehicle name must not be blank")
        @Size(max = 100, message = "Vehicle name must not exceed 100 characters")
        String name,

        @Schema(description = "Loại phương tiện", example = "TRAIN")
        @NotNull(message = "Vehicle type is required (TRAIN or BUS)") //NOT null chat hon
        VehicleType vehicleType,

        @Schema(description = "Đơn vị vận hành / Nhà xe", example = "Tổng công ty Đường sắt VN")
        @NotBlank(message = "Operator must not be blank")
        @Size(max = 100, message = "Operator must not exceed 100 characters")
        String operator,

        @Schema(description = "Trạng thái phương tiện. Nếu không truyền, mặc định là ACTIVE", example = "ACTIVE")
        VehicleStatus status
) {

    public VehicleCreateRequest {
        if (code != null) {
            code = code.trim().toUpperCase();
        }
        if (name != null) {
            name = name.trim();
        }
        if (operator != null) {
            operator = operator.trim();
        }
        if (status == null) {
            status = VehicleStatus.ACTIVE;
        }
    }
}
