package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InvoiceItemRequest {
    private Long serviceId;

    @NotBlank(message = "Mô tả sản phẩm/dịch vụ không được để trống")
    private String description;

    @NotNull(message = "Số lượng không được để trống")
    @DecimalMin(value = "1", message = "Số lượng tối thiểu là 1")
    private Integer quantity;

    @NotNull(message = "Đơn giá không được để trống")
    @DecimalMin(value = "0.0", message = "Đơn giá không được âm")
    private BigDecimal unitPrice;

    @DecimalMin(value = "0.0", message = "Thuế suất không được âm")
    private BigDecimal taxRate;
}

