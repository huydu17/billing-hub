package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
public class SubscriptionResponse {
    private Long id;
    private Long customerId;
    private String customerName;
    private Long serviceId;
    private String serviceName;
    private CustomerActivityResponse.CustomerSummary customer;
    private ServiceSummary service;
    private List<SubscriptionItemResponse> items;
    private int itemCount;
    private SubscriptionStatus status;
    private BillingCycle billingCycle;
    private BigDecimal contractedPrice;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate nextBillDate;
    private UserSummaryResponse createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long initialInvoiceId;
    private String initialInvoiceNumber;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(NON_NULL)
    public static class ServiceSummary {
        private Long id;
        private String name;
        private BigDecimal price;
        private BigDecimal taxRate;
    }
}
