package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.response.DashboardStatsResponse;
import vn.java.b2bsystem.dto.response.MonthlyRevenueResponse;
import vn.java.b2bsystem.entity.Payment;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.PaymentRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.DashboardService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final CustomerRepository customerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @Override
    public DashboardStatsResponse getDashboardStats() {
        long totalCustomers = customerRepository.countByIsDeletedFalse();
        long activeCustomers = customerRepository.countByIsDeletedFalseAndStatus(CustomerStatus.ACTIVE);
        long leadCustomers = customerRepository.countByIsDeletedFalseAndStatus(CustomerStatus.LEAD);

        long activeSubscriptions = subscriptionRepository.countByStatus(SubscriptionStatus.ACTIVE);

        BigDecimal totalRevenue = paymentRepository.sumAmountByStatus(PaymentStatus.CONFIRMED);

        long pendingInvoicesCount = invoiceRepository.countByStatusIn(List.of(InvoiceStatus.ISSUED, InvoiceStatus.DRAFT));
        long overdueInvoicesCount = invoiceRepository.countByStatus(InvoiceStatus.OVERDUE);
        BigDecimal totalOverdueAmount = invoiceRepository.sumTotalAmountByStatus(InvoiceStatus.OVERDUE);

        return DashboardStatsResponse.builder()
                .totalCustomers(totalCustomers)
                .activeCustomers(activeCustomers)
                .leadCustomers(leadCustomers)
                .activeSubscriptions(activeSubscriptions)
                .totalRevenue(totalRevenue)
                .pendingInvoicesCount(pendingInvoicesCount)
                .overdueInvoicesCount(overdueInvoicesCount)
                .totalOverdueAmount(totalOverdueAmount)
                .build();
    }

    @Override
    public List<MonthlyRevenueResponse> getMonthlyRevenueChart() {
        // Tạo map 8 tháng gần nhất với giá trị mặc định là 0
        Map<String, BigDecimal> monthlyData = new LinkedHashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/yyyy");
        LocalDate now = LocalDate.now();

        for (int i = 7; i >= 0; i--) {
            LocalDate monthDate = now.minusMonths(i);
            String label = "T" + monthDate.getMonthValue();
            monthlyData.put(monthDate.format(formatter), BigDecimal.ZERO);
        }

        LocalDateTime eightMonthsAgo = now.minusMonths(7).withDayOfMonth(1).atStartOfDay();
        List<Payment> recentPayments = paymentRepository.findByStatusAndPaidAtAfterOrderByPaidAtAsc(
                PaymentStatus.CONFIRMED, eightMonthsAgo);

        for (Payment payment : recentPayments) {
            if (payment.getPaidAt() != null) {
                String monthKey = payment.getPaidAt().format(formatter);
                if (monthlyData.containsKey(monthKey)) {
                    monthlyData.put(monthKey, monthlyData.get(monthKey).add(payment.getAmount()));
                }
            }
        }

        List<MonthlyRevenueResponse> result = new ArrayList<>();
        monthlyData.forEach((key, val) -> {
            String[] parts = key.split("/");
            String displayLabel = "Tháng " + Integer.parseInt(parts[0]);
            result.add(new MonthlyRevenueResponse(displayLabel, val));
        });

        return result;
    }
}
