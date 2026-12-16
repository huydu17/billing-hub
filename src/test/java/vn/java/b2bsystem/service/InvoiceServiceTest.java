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
import vn.java.b2bsystem.dto.request.InvoiceCreateRequest;
import vn.java.b2bsystem.dto.request.InvoiceItemRequest;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.entity.*;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.messaging.event.InvoiceIssuedEvent;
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
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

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

        InvoiceResponse response = invoiceService.issueInvoice(100L, adminUser);

        assertNotNull(response);
        assertEquals(InvoiceStatus.ISSUED, response.getStatus());
        assertEquals(LocalDate.now(), response.getIssueDate());

        ArgumentCaptor<InvoiceIssuedEvent> eventCaptor = ArgumentCaptor.forClass(InvoiceIssuedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        assertEquals(100L, eventCaptor.getValue().getInvoiceId());
        assertEquals("INV-202610-0001", eventCaptor.getValue().getInvoiceNumber());
        assertEquals("vng@contact.vn", eventCaptor.getValue().getCustomerEmail());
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

    @Test
    @DisplayName("Chặn lập hóa đơn thủ công khi khách hàng đang bị SUSPENDED")
    void createInvoice_SuspendedCustomer_ThrowsApiException() {
        testCustomer.setStatus(CustomerStatus.SUSPENDED);
        when(customerRepository.findById(10L)).thenReturn(Optional.of(testCustomer));

        InvoiceCreateRequest request = new InvoiceCreateRequest();
        request.setCustomerId(10L);
        InvoiceItemRequest item = new InvoiceItemRequest();
        item.setDescription("Phí cài đặt");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.valueOf(500000));
        request.setItems(List.of(item));

        ApiException ex = assertThrows(ApiException.class, () -> invoiceService.createInvoice(request, adminUser));
        assertTrue(ex.getMessage().contains("tạm ngưng"));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Chặn lập hóa đơn thủ công khi khách hàng đã ngừng sử dụng (CHURNED)")
    void createInvoice_ChurnedCustomer_ThrowsApiException() {
        testCustomer.setStatus(CustomerStatus.CHURNED);
        when(customerRepository.findById(10L)).thenReturn(Optional.of(testCustomer));

        InvoiceCreateRequest request = new InvoiceCreateRequest();
        request.setCustomerId(10L);
        InvoiceItemRequest item = new InvoiceItemRequest();
        item.setDescription("Phí dịch vụ");
        item.setQuantity(1);
        item.setUnitPrice(BigDecimal.valueOf(500000));
        request.setItems(List.of(item));

        ApiException ex = assertThrows(ApiException.class, () -> invoiceService.createInvoice(request, adminUser));
        assertTrue(ex.getMessage().contains("ngừng sử dụng"));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Chặn lập hóa đơn khi chọn trùng lặp cùng một dịch vụ trên nhiều dòng")
    void createInvoice_DuplicateService_ThrowsApiException() {
        Service activeService = Service.builder()
                .id(5L)
                .name("Cloud Server")
                .price(BigDecimal.valueOf(2000000))
                .taxRate(BigDecimal.TEN)
                .isActive(true)
                .build();

        when(customerRepository.findById(10L)).thenReturn(Optional.of(testCustomer));
        when(serviceRepository.findById(5L)).thenReturn(Optional.of(activeService));

        InvoiceItemRequest item1 = new InvoiceItemRequest();
        item1.setServiceId(5L);
        item1.setDescription("Cloud Server");
        item1.setQuantity(1);
        item1.setUnitPrice(BigDecimal.valueOf(2000000));

        InvoiceItemRequest item2 = new InvoiceItemRequest();
        item2.setServiceId(5L);
        item2.setDescription("Cloud Server");
        item2.setQuantity(2);
        item2.setUnitPrice(BigDecimal.valueOf(2000000));

        InvoiceCreateRequest request = new InvoiceCreateRequest();
        request.setCustomerId(10L);
        request.setItems(List.of(item1, item2));

        ApiException ex = assertThrows(ApiException.class, () -> invoiceService.createInvoice(request, adminUser));
        assertTrue(ex.getMessage().contains("trùng lặp"));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Không được phát hành lại hóa đơn đang ở trạng thái OVERDUE hoặc ISSUED")
    void issueInvoice_WhenAlreadyOverdue_ThrowsApiException() {
        Invoice overdueInv = Invoice.builder()
                .id(101L)
                .invoiceNumber("INV-202610-0099")
                .customer(testCustomer)
                .status(InvoiceStatus.OVERDUE)
                .build();

        when(invoiceRepository.findById(101L)).thenReturn(Optional.of(overdueInv));

        ApiException ex = assertThrows(ApiException.class, () -> invoiceService.issueInvoice(101L, adminUser));
        assertTrue(ex.getMessage().contains("đã được phát hành"));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Không được hủy hóa đơn đã ghi nhận thanh toán một phần")
    void cancelInvoice_WhenPartiallyPaid_ThrowsApiException() {
        Invoice issuedInv = Invoice.builder()
                .id(102L)
                .invoiceNumber("INV-202610-0100")
                .customer(testCustomer)
                .status(InvoiceStatus.ISSUED)
                .totalAmount(BigDecimal.valueOf(5000000))
                .build();

        when(invoiceRepository.findById(102L)).thenReturn(Optional.of(issuedInv));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(102L, PaymentStatus.CONFIRMED))
                .thenReturn(BigDecimal.valueOf(2000000));

        ApiException ex = assertThrows(ApiException.class, () -> invoiceService.cancelInvoice(102L, adminUser));
        assertTrue(ex.getMessage().contains("thanh toán một phần"));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }
}
