package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.dto.request.InvoiceCreateRequest;
import vn.java.b2bsystem.dto.request.InvoiceItemRequest;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.entity.*;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.*;
import vn.java.b2bsystem.service.implementation.InvoiceServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoiceItemRepository invoiceItemRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private SystemSettingRepository systemSettingRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private InvoicePdfService invoicePdfService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private InvoiceServiceImpl invoiceService;

    private User adminUser;
    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L)
                .email("admin@billinghub.vn")
                .firstName("Admin")
                .lastName("System")
                .build();

        testCustomer = Customer.builder()
                .id(10L)
                .name("Công ty TNHH VNG")
                .email("vng@contact.vn")
                .type(CustomerType.ENTERPRISE)
                .status(CustomerStatus.ACTIVE)
                .isDeleted(false)
                .build();
    }

    @Test
    @DisplayName("Tạo hóa đơn mới và tính toán đúng tiền hàng, thuế VAT và tổng tiền")
    void createInvoice_Success() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(testCustomer));

        InvoiceCreateRequest request = new InvoiceCreateRequest();
        request.setCustomerId(10L);
        request.setBillingPeriod("10/2026");
        request.setDiscount(BigDecimal.ZERO);
        request.setTaxRate(BigDecimal.valueOf(10)); // VAT 10%
        request.setStatus(InvoiceStatus.DRAFT);

        InvoiceItemRequest item1 = new InvoiceItemRequest();
        item1.setDescription("Internet Cáp quang 100Mbps");
        item1.setQuantity(2);
        item1.setUnitPrice(BigDecimal.valueOf(500000)); // 2 * 500.000 = 1.000.000

        request.setItems(List.of(item1));

        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice inv = invocation.getArgument(0);
            inv.setId(100L);
            return inv;
        });

        InvoiceResponse response = invoiceService.createInvoice(request, adminUser);

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertNotNull(response.getInvoiceNumber());
        assertTrue(response.getInvoiceNumber().startsWith("INV-"));
        assertEquals(0, BigDecimal.valueOf(1000000).compareTo(response.getSubtotal()));
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(response.getTaxAmount())); // 10% VAT
        assertEquals(0, BigDecimal.valueOf(1100000).compareTo(response.getTotalAmount()));
        assertEquals(InvoiceStatus.DRAFT, response.getStatus());

        verify(invoiceRepository, times(1)).save(any(Invoice.class));
        verify(invoiceItemRepository, times(1)).save(any(InvoiceItem.class));
    }

    @Test
    @DisplayName("Phát hành hóa đơn từ DRAFT sang ISSUED")
    void issueInvoice_Success() {
        Invoice invoice = Invoice.builder()
                .id(100L)
                .invoiceNumber("INV-202610-0001")
                .customer(testCustomer)
                .status(InvoiceStatus.DRAFT)
                .subtotal(BigDecimal.valueOf(1000000))
                .taxRate(BigDecimal.valueOf(10))
                .taxAmount(BigDecimal.valueOf(100000))
                .totalAmount(BigDecimal.valueOf(1100000))
                .items(new ArrayList<>())
                .build();

        when(invoiceRepository.findById(100L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(systemSettingRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(
                SystemSetting.builder().autoSendEmail(true).build()
        ));
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(new byte[]{1, 2, 3});

        InvoiceResponse response = invoiceService.issueInvoice(100L, adminUser);

        assertNotNull(response);
        assertEquals(InvoiceStatus.ISSUED, response.getStatus());
        assertEquals(LocalDate.now(), response.getIssueDate());
        verify(invoicePdfService, times(1)).generateInvoicePdf(any(Invoice.class));
        verify(emailService, times(1)).sendInvoiceIssuedEmail(any(Invoice.class), any(byte[].class));
    }

    @Test
    @DisplayName("Hủy hóa đơn chưa thanh toán thành công")
    void cancelInvoice_Success() {
        Invoice invoice = Invoice.builder()
                .id(100L)
                .invoiceNumber("INV-202610-0001")
                .customer(testCustomer)
                .status(InvoiceStatus.ISSUED)
                .subtotal(BigDecimal.valueOf(1000000))
                .totalAmount(BigDecimal.valueOf(1100000))
                .items(new ArrayList<>())
                .build();

        when(invoiceRepository.findById(100L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvoiceResponse response = invoiceService.cancelInvoice(100L, adminUser);

        assertEquals(InvoiceStatus.CANCELLED, response.getStatus());
    }

    @Test
    @DisplayName("Không được phép hủy hóa đơn đã thanh toán hoàn tất")
    void cancelInvoice_WhenPaid_ThrowsException() {
        Invoice invoice = Invoice.builder()
                .id(100L)
                .status(InvoiceStatus.PAID)
                .build();

        when(invoiceRepository.findById(100L)).thenReturn(Optional.of(invoice));

        assertThrows(ApiException.class, () -> invoiceService.cancelInvoice(100L, adminUser));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }
}
