package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.java.b2bsystem.enumeration.PaymentMethod;

import java.math.BigDecimal;

@Data
public class PaymentCreateRequest {
    @NotNull(message = "Mã hóa đơn không được để trống")
    private Long invoiceId;

    @NotNull(message = "Số tiền thanh toán không được để trống")
    @DecimalMin(value = "1000", message = "Số tiền thanh toán tối thiểu là 1.000 VNĐ")
    private BigDecimal amount;

    @NotNull(message = "Phương thức thanh toán không được để trống")
    private PaymentMethod method;

    private String referenceCode;

    private String notes;
}

