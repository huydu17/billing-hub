package vn.java.b2bsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.java.b2bsystem.enumeration.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceResponse {
    private Long id;
    private String invoiceNumber;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String customerAddress;
    private Long subscriptionId;
    private String billingPeriod;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private InvoiceStatus status;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private String notes;
    private LocalDateTime lastReminderSentAt;
    private String createdByName;
    private LocalDateTime createdAt;
    private List<InvoiceItemResponse> items;
}
