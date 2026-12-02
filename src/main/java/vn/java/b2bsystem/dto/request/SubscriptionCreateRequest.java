package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.java.b2bsystem.enumeration.BillingCycle;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SubscriptionCreateRequest {
    @NotNull(message = "Mã khách hàng không được để trống")
    private Long customerId;

    @NotNull(message = "Mã dịch vụ không được để trống")
    private Long serviceId;

    @NotNull(message = "Chu kỳ thanh toán không được để trống")
    private BillingCycle billingCycle;

    private BigDecimal contractedPrice;

    private LocalDate startDate;
}