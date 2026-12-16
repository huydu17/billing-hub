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
import vn.java.b2bsystem.dto.response.DunningBatchResult;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.messaging.event.DunningReminderEvent;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.PaymentRepository;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.implementation.DunningScheduledServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DunningScheduledServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private CustomerActivityRepository customerActivityRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private SystemSettingRepository systemSettingRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private DunningScheduledServiceImpl dunningScheduledService;

    private User adminUser;
    private Customer customer;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L)
                .email("admin@billinghub.vn")
                .firstName("Admin")
                .lastName("Hệ thống")
                .build();

        customer = Customer.builder()
                .id(10L)
                .name("Công ty CP FPT")
                .email("finance@fpt.com.vn")
                .type(CustomerType.ENTERPRISE)
                .build();
    }

    @Test
    @DisplayName("Quét và chuyển trạng thái các hóa đơn ISSUED quá hạn sang OVERDUE")
    void testScanAndMarkOverdueInvoices() {
        LocalDate today = LocalDate.now();
        Invoice overdueInvoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-202610-0001")
                .customer(customer)
                .totalAmount(new BigDecimal("10000000"))
                .status(InvoiceStatus.ISSUED)
                .dueDate(today.minusDays(2))
                .createdBy(adminUser)
                .build();

        when(invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today))
                .thenReturn(List.of(overdueInvoice));
        when(invoiceRepository.findUnpaidInvoicesForDunning())
                .thenReturn(Collections.emptyList());

        DunningBatchResult result = dunningScheduledService.executeDunningJob();

        assertEquals(1, result.getOverdueInvoicesCount());
        assertEquals(InvoiceStatus.OVERDUE, overdueInvoice.getStatus());
        verify(invoiceRepository, times(1)).save(overdueInvoice);
    }

    @Test
    @DisplayName("Gửi email nhắc nợ khi hóa đơn rơi vào mốc sắp đến hạn trong 3 ngày")
    void testSendScheduledDunningReminders_MilestoneDueIn3Days() {
        LocalDate today = LocalDate.now();
        Invoice invoice = Invoice.builder()
                .id(2L)
                .invoiceNumber("INV-202610-0002")
                .customer(customer)
                .totalAmount(new BigDecimal("5000000"))
                .status(InvoiceStatus.ISSUED)
                .dueDate(today.plusDays(3))
                .createdBy(adminUser)
                .build();

        when(invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today))
                .thenReturn(Collections.emptyList());
        when(invoiceRepository.findUnpaidInvoicesForDunning())
                .thenReturn(List.of(invoice));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(eq(2L), eq(PaymentStatus.CONFIRMED)))
                .thenReturn(BigDecimal.ZERO);

        DunningBatchResult result = dunningScheduledService.executeDunningJob();

        assertEquals(1, result.getReminderEmailsSentCount());
        assertEquals(0, result.getSkippedDueToAntiSpamCount());
        assertNotNull(invoice.getLastReminderSentAt());
        ArgumentCaptor<DunningReminderEvent> eventCaptor = ArgumentCaptor.forClass(DunningReminderEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        DunningReminderEvent published = eventCaptor.getValue();
        assertEquals("Công ty CP FPT", published.getCustomerName());
        assertEquals("finance@fpt.com.vn", published.getCustomerEmail());
        assertEquals("INV-202610-0002", published.getInvoiceNumber());
        assertEquals("5000000", published.getRemainingAmount());
        assertEquals(today.plusDays(3).toString(), published.getDueDate());
        assertTrue(published.getMilestoneText().contains("Sắp đến hạn trong 3 ngày"));
        verify(customerActivityRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("Cơ chế Anti-Spam: Không gửi 2 email nhắc nợ trong cùng 1 ngày cho 1 hóa đơn")
    void testAntiSpam_DoesNotSendTwiceInSameDay() {
        LocalDate today = LocalDate.now();
        Invoice invoice = Invoice.builder()
                .id(3L)
                .invoiceNumber("INV-202610-0003")
                .customer(customer)
                .totalAmount(new BigDecimal("8000000"))
                .status(InvoiceStatus.ISSUED)
                .dueDate(today) // Đến hạn hôm nay
                .lastReminderSentAt(LocalDateTime.now()) // Đã gửi sáng nay
                .createdBy(adminUser)
                .build();

        when(invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today))
                .thenReturn(Collections.emptyList());
        when(invoiceRepository.findUnpaidInvoicesForDunning())
                .thenReturn(List.of(invoice));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(eq(3L), eq(PaymentStatus.CONFIRMED)))
                .thenReturn(BigDecimal.ZERO);

        DunningBatchResult result = dunningScheduledService.executeDunningJob();

        assertEquals(0, result.getReminderEmailsSentCount());
        assertEquals(1, result.getSkippedDueToAntiSpamCount());
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("Hóa đơn đã thanh toán đầy đủ không bao giờ bị gửi email đòi nợ")
    void testFullyPaidInvoice_NotReminded() {
        LocalDate today = LocalDate.now();
        Invoice invoice = Invoice.builder()
                .id(4L)
                .invoiceNumber("INV-202610-0004")
                .customer(customer)
                .totalAmount(new BigDecimal("10000000"))
                .status(InvoiceStatus.ISSUED)
                .dueDate(today.plusDays(3))
                .createdBy(adminUser)
                .build();

        when(invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today))
                .thenReturn(Collections.emptyList());
        when(invoiceRepository.findUnpaidInvoicesForDunning())
                .thenReturn(List.of(invoice));
        // Đã thanh toán đủ 10 triệu
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(eq(4L), eq(PaymentStatus.CONFIRMED)))
                .thenReturn(new BigDecimal("10000000"));

        DunningBatchResult result = dunningScheduledService.executeDunningJob();

        assertEquals(0, result.getReminderEmailsSentCount());
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("Auto-Suspend: Tự động khóa khách hàng ACTIVE khi hóa đơn quá hạn >= 15 ngày và autoSuspend=true")
    void testAutoSuspendCustomer_WhenOverdue15Days() {
        LocalDate today = LocalDate.now();
        Customer activeCustomer = Customer.builder()
                .id(20L)
                .name("Công ty Quá Hạn")
                .email("debt@overdue.vn")
                .status(CustomerStatus.ACTIVE)
                .type(CustomerType.ENTERPRISE)
                .build();

        Invoice overdue15Days = Invoice.builder()
                .id(5L)
                .invoiceNumber("INV-202610-0005")
                .customer(activeCustomer)
                .totalAmount(new BigDecimal("10000000"))
                .status(InvoiceStatus.OVERDUE)
                .dueDate(today.minusDays(15))
                .createdBy(adminUser)
                .build();

        when(systemSettingRepository.findFirstByOrderByIdAsc())
                .thenReturn(Optional.of(SystemSetting.builder().autoSuspend(true).build()));
        when(invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today))
                .thenReturn(Collections.emptyList());
        when(invoiceRepository.findUnpaidInvoicesForDunning())
                .thenReturn(List.of(overdue15Days));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(eq(5L), eq(PaymentStatus.CONFIRMED)))
                .thenReturn(BigDecimal.ZERO);

        DunningBatchResult result = dunningScheduledService.executeDunningJob();

        assertEquals(1, result.getSuspendedCustomersCount());
        assertEquals(CustomerStatus.SUSPENDED, activeCustomer.getStatus());
        verify(customerRepository, times(1)).save(activeCustomer);
    }

    @Test
    @DisplayName("Auto-Suspend: Vẫn tự động khóa khách hàng ACTIVE khi hóa đơn quá hạn 18 ngày (không rơi vào mốc gửi mail)")
    void testAutoSuspendCustomer_WhenOverdue18DaysNonMilestone() {
        LocalDate today = LocalDate.now();
        Customer activeCustomer = Customer.builder()
                .id(21L)
                .name("Công ty Nợ Lâu")
                .email("late@company.vn")
                .status(CustomerStatus.ACTIVE)
                .type(CustomerType.ENTERPRISE)
                .build();

        Invoice overdue18Days = Invoice.builder()
                .id(6L)
                .invoiceNumber("INV-202610-0006")
                .customer(activeCustomer)
                .totalAmount(new BigDecimal("15000000"))
                .status(InvoiceStatus.OVERDUE)
                .dueDate(today.minusDays(18))
                .createdBy(adminUser)
                .build();

        when(systemSettingRepository.findFirstByOrderByIdAsc())
                .thenReturn(Optional.of(SystemSetting.builder().autoSuspend(true).build()));
        when(invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today))
                .thenReturn(Collections.emptyList());
        when(invoiceRepository.findUnpaidInvoicesForDunning())
                .thenReturn(List.of(overdue18Days));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(eq(6L), eq(PaymentStatus.CONFIRMED)))
                .thenReturn(BigDecimal.ZERO);

        DunningBatchResult result = dunningScheduledService.executeDunningJob();

        assertEquals(0, result.getReminderEmailsSentCount());
        assertEquals(1, result.getSuspendedCustomersCount());
        assertEquals(CustomerStatus.SUSPENDED, activeCustomer.getStatus());
        verify(customerRepository, times(1)).save(activeCustomer);
    }
}
