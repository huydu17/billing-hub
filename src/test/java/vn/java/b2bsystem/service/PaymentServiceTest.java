package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.dto.request.PaymentCreateRequest;
import vn.java.b2bsystem.dto.response.PaymentResponse;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.Payment;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentMethod;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.PaymentRepository;
import vn.java.b2bsystem.service.implementation.PaymentServiceImpl;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private vn.java.b2bsystem.service.AuditLogService auditLogService;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private User accountantUser;
    private Invoice testInvoice;

    @BeforeEach
    void setUp() {
        accountantUser = User.builder()
                .id(2L)
                .email("accountant@billinghub.vn")
                .firstName("Mai")
                .lastName("Trần")
                .build();

        Customer customer = Customer.builder()
                .id(1L)
                .name("Công ty TNHH VNG")
                .type(CustomerType.ENTERPRISE)
                .build();

        testInvoice = Invoice.builder()
                .id(50L)
                .invoiceNumber("INV-202610-0001")
                .customer(customer)
                .status(InvoiceStatus.ISSUED)
                .totalAmount(BigDecimal.valueOf(10000000)) // 10.000.000 VNĐ
                .build();
    }

    @Test
    @DisplayName("Thanh toán đủ 100% số tiền -> Hóa đơn tự động chuyển sang PAID")
    void createPayment_Success_AutoReconcileToPaid() {
        when(invoiceRepository.findById(50L)).thenReturn(Optional.of(testInvoice));
        // Chưa thanh toán đồng nào trước đó
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(50L, PaymentStatus.CONFIRMED)).thenReturn(BigDecimal.ZERO);

        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setInvoiceId(50L);
        request.setAmount(BigDecimal.valueOf(10000000)); // Trả đủ 10 triệu
        request.setMethod(PaymentMethod.BANK_TRANSFER);
        request.setReferenceCode("VCB-123456789");

        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentResponse response = paymentService.createPayment(request, accountantUser);

        assertNotNull(response);
        assertEquals(0, BigDecimal.valueOf(10000000).compareTo(response.getAmount()));
        assertEquals(PaymentStatus.CONFIRMED, response.getStatus());

        // Kiểm tra hóa đơn đã được chuyển sang PAID
        assertEquals(InvoiceStatus.PAID, testInvoice.getStatus());
        verify(invoiceRepository, times(1)).save(testInvoice);
    }

    @Test
    @DisplayName("Thanh toán một phần (trả góp) -> Hóa đơn vẫn giữ nguyên trạng thái ISSUED")
    void createPayment_PartialPayment_InvoiceRemainsIssued() {
        when(invoiceRepository.findById(50L)).thenReturn(Optional.of(testInvoice));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(50L, PaymentStatus.CONFIRMED)).thenReturn(BigDecimal.ZERO);

        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setInvoiceId(50L);
        request.setAmount(BigDecimal.valueOf(4000000)); // Mới trả 4 triệu trên 10 triệu
        request.setMethod(PaymentMethod.BANK_TRANSFER);

        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(2L);
            return p;
        });

        PaymentResponse response = paymentService.createPayment(request, accountantUser);

        assertNotNull(response);
        // Hóa đơn vẫn ở trạng thái ISSUED vì chưa trả đủ
        assertEquals(InvoiceStatus.ISSUED, testInvoice.getStatus());
        verify(invoiceRepository, never()).save(testInvoice);
    }

    @Test
    @DisplayName("Thanh toán số tiền lớn hơn số tiền còn nợ -> Báo lỗi chặn")
    void createPayment_WhenOverpaying_ThrowsException() {
        when(invoiceRepository.findById(50L)).thenReturn(Optional.of(testInvoice));
        // Đã thanh toán 8 triệu, chỉ còn nợ 2 triệu
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(50L, PaymentStatus.CONFIRMED)).thenReturn(BigDecimal.valueOf(8000000));

        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setInvoiceId(50L);
        request.setAmount(BigDecimal.valueOf(3000000)); // Cố trả 3 triệu (vượt quá 2 triệu còn nợ)
        request.setMethod(PaymentMethod.CASH);

        assertThrows(ApiException.class, () -> paymentService.createPayment(request, accountantUser));
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    @DisplayName("Không được phép ghi nhận thanh toán cho hóa đơn DRAFT")
    void createPayment_WhenInvoiceDraft_ThrowsException() {
        testInvoice.setStatus(InvoiceStatus.DRAFT);
        when(invoiceRepository.findById(50L)).thenReturn(Optional.of(testInvoice));

        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setInvoiceId(50L);
        request.setAmount(BigDecimal.valueOf(1000000));
        request.setMethod(PaymentMethod.CASH);

        assertThrows(ApiException.class, () -> paymentService.createPayment(request, accountantUser));
        verify(paymentRepository, never()).save(any(Payment.class));
    }
}

