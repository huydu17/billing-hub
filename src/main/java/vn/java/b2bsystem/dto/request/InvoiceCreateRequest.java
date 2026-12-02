package vn.java.b2bsystem.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.java.b2bsystem.enumeration.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class InvoiceCreateRequest {
    @NotNull(message = "Mã khách hàng không được để trống")
    private Long customerId;

    private Long subscriptionId;

    private String billingPeriod;

    private BigDecimal discount;

    private BigDecimal taxRate;

    private LocalDate issueDate;

    private LocalDate dueDate;

    private String notes;

    private InvoiceStatus status;

    @NotEmpty(message = "Hóa đơn phải có ít nhất một dòng chi tiết")
    @Valid
    private List<InvoiceItemRequest> items;
}

