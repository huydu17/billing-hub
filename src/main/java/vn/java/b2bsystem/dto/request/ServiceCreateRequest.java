package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ServiceCreateRequest {
    @NotBlank(message = "Tên dịch vụ không được để trống")
    private String name;

    private String description;

    @NotNull(message = "Giá dịch vụ không được để trống")
    @DecimalMin(value = "0.0", message = "Giá dịch vụ không được âm")
    private BigDecimal price;

    @NotNull(message = "Thuế suất không được để trống")
    @DecimalMin(value = "0.0", message = "Thuế suất không được âm")
    private BigDecimal taxRate;

    private Boolean isActive = true;
}