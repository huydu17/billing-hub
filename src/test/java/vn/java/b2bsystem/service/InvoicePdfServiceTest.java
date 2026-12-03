package vn.java.b2bsystem.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.InvoiceItem;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.service.implementation.InvoicePdfServiceImpl;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoicePdfServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private SystemSettingRepository systemSettingRepository;

    @InjectMocks
    private InvoicePdfServiceImpl invoicePdfService;

    @Test
    @DisplayName("Render tệp PDF hóa đơn hợp lệ (%PDF-) với dữ liệu tiếng Việt đầy đủ")
    void generateInvoicePdf_ValidPdfOutput() {
        Customer customer = Customer.builder()
                .id(1L)
                .name("Công ty CP Công nghệ VinaTech Việt Nam")
                .email("contact@vinatech.vn")
                .phone("02438889999")
                .address("Tòa nhà Keangnam Landmark 72, Hà Nội")
                .type(CustomerType.ENTERPRISE)
                .build();

        Service service = Service.builder()
                .id(1L)
                .name("Cloud Server Enterprise Dedicated")
                .build();

        InvoiceItem item = InvoiceItem.builder()
                .id(1L)
                .service(service)
                .description("Dịch vụ máy chủ ảo chuyên dụng kỳ 2026-11")
                .quantity(1)
                .unitPrice(new BigDecimal("4500000.00"))
                .amount(new BigDecimal("4500000.00"))
                .build();

        Invoice invoice = Invoice.builder()
                .id(99L)
                .invoiceNumber("INV-202611-0099")
                .customer(customer)
                .billingPeriod("2026-11")
                .subtotal(new BigDecimal("4500000.00"))
                .discount(new BigDecimal("500000.00"))
                .taxRate(new BigDecimal("10.00"))
                .taxAmount(new BigDecimal("400000.00"))
                .totalAmount(new BigDecimal("4400000.00"))
                .status(InvoiceStatus.ISSUED)
                .issueDate(LocalDate.of(2026, 11, 1))
                .dueDate(LocalDate.of(2026, 11, 16))
                .notes("Cước dịch vụ tháng 11/2026")
                .items(List.of(item))
                .build();

        when(systemSettingRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(
                SystemSetting.builder()
                        .companyName("CÔNG TY TNHH CÔNG NGHỆ VNPT-IT")
                        .taxCode("0101234567")
                        .address("57 Huỳnh Thúc Kháng, Đống Đa, Hà Nội")
                        .phone("1800 1260")
                        .email("support@vnpt.vn")
                        .bankAccount("0123456789")
                        .bankName("Vietcombank")
                        .build()
        ));

        byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoice);

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 1000, "PDF phải có dung lượng hợp lệ");
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header, "Tệp sinh ra phải có chữ ký PDF hợp lệ");
    }
}
