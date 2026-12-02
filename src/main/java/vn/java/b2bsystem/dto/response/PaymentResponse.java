package vn.java.b2bsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentMethod;
import vn.java.b2bsystem.enumeration.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private Long invoiceId;
    private String invoiceNumber;
    private Long customerId;
    private String customerName;
    private BigDecimal invoiceTotalAmount;
    private BigDecimal amount;
    private PaymentMethod method;
    private PaymentStatus status;
    private String referenceCode;
    private String notes;
    private LocalDateTime paidAt;
    private String recordedByName;
    private InvoiceStatus invoiceStatusAfterPayment;
}

