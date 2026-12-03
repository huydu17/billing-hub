package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.dto.response.AutoBillingBatchResult;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.InvoiceItemRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.implementation.AutoBillingServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoBillingServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoiceItemRepository invoiceItemRepository;
    @Mock
    private CustomerActivityRepository customerActivityRepository;
    @Mock
    private SystemSettingRepository systemSettingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private InvoicePdfService invoicePdfService;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private AutoBillingServiceImpl autoBillingService;

    private User adminUser;
    private Customer activeCustomer;
    private Service cloudService;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L)
                .email("admin@billinghub.vn")
                .firstName("Admin")
                .lastName("System")
                .build();

        activeCustomer = Customer.builder()
                .id(10L)
                .name("Công ty CP VinaTech")
                .email("finance@vinatech.vn")
                .type(CustomerType.ENTERPRISE)
                .status(CustomerStatus.ACTIVE)
                .isDeleted(false)
                .build();

        cloudService = Service.builder()
                .id(5L)
                .name("Cloud Server Enterprise")
                .price(new BigDecimal("4500000.00"))
                .taxRate(new BigDecimal("10.00"))
                .isActive(true)
                .build();
    }

    @Test
    @DisplayName("Auto-billing tạo hóa đơn DRAFT, cập nhật nextBillDate và không gửi email khi autoIssue=false")
    void executeAutoBilling_DraftMode_Success() {
        LocalDate runDate = LocalDate.of(2026, 11, 1);
        Subscription sub = Subscription.builder()
                .id(100L)
                .customer(activeCustomer)
                .service(cloudService)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.MONTHLY)
                .contractedPrice(new BigDecimal("4500000.00"))
                .startDate(LocalDate.of(2026, 5, 1))
                .nextBillDate(runDate)
                .createdBy(adminUser)
                .build();

        when(subscriptionRepository.findByStatusAndNextBillDateLessThanEqual(SubscriptionStatus.ACTIVE, runDate))
                .thenReturn(List.of(sub));
        when(systemSettingRepository.findFirstByOrderByIdAsc())
                .thenReturn(Optional.of(SystemSetting.builder().defaultVat("10").autoSendEmail(true).build()));
        when(invoiceRepository.existsBySubscriptionIdAndBillingPeriod(100L, "2026-11")).thenReturn(false);
        when(invoiceRepository.findByInvoiceNumber(any())).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice i = inv.getArgument(0);
            i.setId(500L);
            return i;
        });

        AutoBillingBatchResult result = autoBillingService.executeAutoBilling(runDate, false, adminUser);

        assertEquals(1, result.getScannedSubscriptionsCount());
        assertEquals(1, result.getGeneratedInvoicesCount());
        assertEquals(0, result.getIssuedAndEmailedCount());
        assertEquals(0, result.getFailedCount());
        assertEquals(LocalDate.of(2026, 12, 1), sub.getNextBillDate());

        verify(invoiceItemRepository, times(1)).save(any());
        verify(subscriptionRepository, times(1)).save(sub);
        verify(emailService, never()).sendInvoiceIssuedEmail(any(), any());
    }

    @Test
    @DisplayName("Auto-billing tạo hóa đơn ISSUED, render PDF và gửi email khi autoIssue=true")
    void executeAutoBilling_AutoIssueMode_SendsPdfEmail() {
        LocalDate runDate = LocalDate.of(2026, 11, 1);
        Subscription sub = Subscription.builder()
                .id(101L)
                .customer(activeCustomer)
                .service(cloudService)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.QUARTERLY)
                .contractedPrice(new BigDecimal("10000000.00"))
                .startDate(LocalDate.of(2026, 8, 1))
                .nextBillDate(runDate)
                .endDate(LocalDate.of(2027, 1, 1))
                .createdBy(adminUser)
                .build();

        when(subscriptionRepository.findByStatusAndNextBillDateLessThanEqual(SubscriptionStatus.ACTIVE, runDate))
                .thenReturn(List.of(sub));
        when(systemSettingRepository.findFirstByOrderByIdAsc())
                .thenReturn(Optional.of(SystemSetting.builder().defaultVat("10").autoSendEmail(true).build()));
        when(invoiceRepository.existsBySubscriptionIdAndBillingPeriod(101L, "2026-Q4")).thenReturn(false);
        when(invoiceRepository.findByInvoiceNumber(any())).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice i = inv.getArgument(0);
            i.setId(501L);
            return i;
        });
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(new byte[]{37, 80, 68, 70});

        AutoBillingBatchResult result = autoBillingService.executeAutoBilling(runDate, true, adminUser);

        assertEquals(1, result.getGeneratedInvoicesCount());
        assertEquals(1, result.getIssuedAndEmailedCount());
        assertEquals(LocalDate.of(2027, 2, 1), sub.getNextBillDate());
        assertEquals(SubscriptionStatus.EXPIRING, sub.getStatus());

        verify(invoicePdfService, times(1)).generateInvoicePdf(any(Invoice.class));
        verify(emailService, times(1)).sendInvoiceIssuedEmail(any(Invoice.class), any(byte[].class));
    }

    @Test
    @DisplayName("Chống trùng kỳ cước và bỏ qua khách hàng bị SUSPENDED")
    void executeAutoBilling_IdempotencyAndSkipSuspended() {
        LocalDate runDate = LocalDate.of(2026, 11, 1);

        Subscription alreadyBilledSub = Subscription.builder()
                .id(102L)
                .customer(activeCustomer)
                .service(cloudService)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.MONTHLY)
                .contractedPrice(new BigDecimal("4500000.00"))
                .nextBillDate(runDate)
                .build();

        Customer suspendedCustomer = Customer.builder()
                .id(11L)
                .name("Công ty Nợ Xấu")
                .status(CustomerStatus.SUSPENDED)
                .isDeleted(false)
                .build();

        Subscription suspendedSub = Subscription.builder()
                .id(103L)
                .customer(suspendedCustomer)
                .service(cloudService)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.MONTHLY)
                .contractedPrice(new BigDecimal("1000000.00"))
                .nextBillDate(runDate)
                .build();

        when(subscriptionRepository.findByStatusAndNextBillDateLessThanEqual(SubscriptionStatus.ACTIVE, runDate))
                .thenReturn(List.of(alreadyBilledSub, suspendedSub));
        when(systemSettingRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(invoiceRepository.existsBySubscriptionIdAndBillingPeriod(eq(102L), eq("2026-11"))).thenReturn(true);

        AutoBillingBatchResult result = autoBillingService.executeAutoBilling(runDate, false, adminUser);

        assertEquals(2, result.getScannedSubscriptionsCount());
        assertEquals(0, result.getGeneratedInvoicesCount());
        assertEquals(1, result.getSkippedAlreadyBilledCount());
        assertEquals(1, result.getSkippedInactiveCustomerCount());
        verify(invoiceRepository, never()).save(any());
    }
}
