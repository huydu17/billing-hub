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
public class CustomerDebtResponse {
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private BigDecimal totalDebt;
    private BigDecimal notDue;
    private BigDecimal overdue30;
    private BigDecimal overdue60;
    private BigDecimal overdue90;
    private long unpaidInvoicesCount;
}

