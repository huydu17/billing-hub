package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import vn.java.b2bsystem.dto.response.AutoBillingBatchResult;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.InvoiceItem;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.SubscriptionItem;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.messaging.event.InvoiceIssuedEvent;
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
    private ApplicationEventPublisher eventPublisher;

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
        verify(eventPublisher, never()).publishEvent(any(Object.class));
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

        AutoBillingBatchResult result = autoBillingService.executeAutoBilling(runDate, true, adminUser);

        assertEquals(1, result.getGeneratedInvoicesCount());
        assertEquals(1, result.getIssuedAndEmailedCount());
        assertEquals(LocalDate.of(2027, 2, 1), sub.getNextBillDate());
        assertEquals(SubscriptionStatus.EXPIRING, sub.getStatus());

        ArgumentCaptor<InvoiceIssuedEvent> eventCaptor = ArgumentCaptor.forClass(InvoiceIssuedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        assertEquals(501L, eventCaptor.getValue().getInvoiceId());
        assertEquals("finance@vinatech.vn", eventCaptor.getValue().getCustomerEmail());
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

    @Test
    @DisplayName("Auto-billing thuê bao đa dịch vụ sinh ĐÚNG 1 hóa đơn với N dòng InvoiceItem và tổng thuế chính xác")
    void executeAutoBilling_MultiItemSubscription_GeneratesSingleInvoiceWithMultipleItems() {
        LocalDate runDate = LocalDate.of(2026, 12, 1);

        Service storageService = Service.builder()
                .id(6L)
                .name("Cloud Storage 1TB")
                .price(new BigDecimal("500000.00"))
                .taxRate(new BigDecimal("8.00"))
                .isActive(true)
                .build();

        SubscriptionItem item1 = SubscriptionItem.builder()
                .id(1L)
                .service(cloudService)
                .quantity(2)
                .unitPrice(new BigDecimal("4500000.00"))
                .amount(new BigDecimal("9000000.00"))
                .build();

        SubscriptionItem item2 = SubscriptionItem.builder()
                .id(2L)
                .service(storageService)
                .quantity(3)
                .unitPrice(new BigDecimal("500000.00"))
                .amount(new BigDecimal("1500000.00"))
                .build();

        Subscription multiSub = Subscription.builder()
                .id(105L)
                .customer(activeCustomer)
                .service(cloudService)
                .items(List.of(item1, item2))
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.MONTHLY)
                .contractedPrice(new BigDecimal("10500000.00"))
                .startDate(LocalDate.of(2026, 11, 1))
                .nextBillDate(runDate)
                .createdBy(adminUser)
                .build();

        when(subscriptionRepository.findByStatusAndNextBillDateLessThanEqual(SubscriptionStatus.ACTIVE, runDate))
                .thenReturn(List.of(multiSub));
        when(systemSettingRepository.findFirstByOrderByIdAsc())
                .thenReturn(Optional.of(SystemSetting.builder().defaultVat("10").autoSendEmail(false).build()));
        when(invoiceRepository.existsBySubscriptionIdAndBillingPeriod(105L, "2026-12")).thenReturn(false);
        when(invoiceRepository.findByInvoiceNumber(any())).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice i = inv.getArgument(0);
            i.setId(505L);
            return i;
        });

        AutoBillingBatchResult result = autoBillingService.executeAutoBilling(runDate, false, adminUser);

        assertEquals(1, result.getGeneratedInvoicesCount());
        assertEquals(0, result.getFailedCount());
        assertEquals(LocalDate.of(2027, 1, 1), multiSub.getNextBillDate());

        ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository, times(1)).save(invoiceCaptor.capture());
        Invoice savedInvoice = invoiceCaptor.getValue();

        // Subtotal = 9,000,000 + 1,500,000 = 10,500,000
        // Tax = 900,000 (10%) + 120,000 (8%) = 1,020,000
        // Total = 11,520,000
        assertEquals(0, new BigDecimal("10500000.00").compareTo(savedInvoice.getSubtotal()));
        assertEquals(0, new BigDecimal("1020000.00").compareTo(savedInvoice.getTaxAmount()));
        assertEquals(0, new BigDecimal("11520000.00").compareTo(savedInvoice.getTotalAmount()));
        assertEquals(InvoiceStatus.DRAFT, savedInvoice.getStatus());

        ArgumentCaptor<InvoiceItem> itemCaptor = ArgumentCaptor.forClass(InvoiceItem.class);
        verify(invoiceItemRepository, times(2)).save(itemCaptor.capture());
        List<InvoiceItem> savedItems = itemCaptor.getAllValues();
        assertEquals(2, savedItems.size());
        assertEquals(2, savedItems.get(0).getQuantity());
        assertEquals(0, new BigDecimal("9000000.00").compareTo(savedItems.get(0).getAmount()));
        assertEquals(3, savedItems.get(1).getQuantity());
        assertEquals(0, new BigDecimal("1500000.00").compareTo(savedItems.get(1).getAmount()));
    }
}
