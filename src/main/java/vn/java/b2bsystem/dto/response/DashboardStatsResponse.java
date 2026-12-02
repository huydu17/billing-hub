package vn.java.b2bsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {
    private long totalCustomers;
    private long activeCustomers;
    private long leadCustomers;
    private long activeSubscriptions;
    private BigDecimal totalRevenue;
    private long pendingInvoicesCount;
    private long overdueInvoicesCount;
    private BigDecimal totalOverdueAmount;
}