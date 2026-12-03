package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.dto.request.InvoiceCreateRequest;
import vn.java.b2bsystem.dto.response.AutoBillingBatchResult;
import vn.java.b2bsystem.dto.response.DunningBatchResult;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.service.AutoBillingService;
import vn.java.b2bsystem.service.DunningScheduledService;
import vn.java.b2bsystem.service.InvoicePdfService;
import vn.java.b2bsystem.service.InvoiceService;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "3. Invoicing & Debt Management", description = "Quản lý Hóa đơn, Phát hành, Hủy, Báo cáo tuổi nợ, Kích hoạt Dunning Job")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final DunningScheduledService dunningScheduledService;
    private final AutoBillingService autoBillingService;
    private final InvoicePdfService invoicePdfService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','ACCOUNTANT') or hasAuthority('ISSUE:INVOICE')")
    public ResponseEntity<HttpResponse> createInvoice(
            @RequestBody @Valid InvoiceCreateRequest form,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        InvoiceResponse invoice = invoiceService.createInvoice(form, authenticatedUser);
        return ResponseEntity.created(URI.create("/api/v1/invoices/" + invoice.getId()))
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("invoice", invoice))
                        .message("Tạo hóa đơn thành công")
                        .status(CREATED)
                        .statusCode(CREATED.value())
                        .build());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:INVOICE')")
    public ResponseEntity<HttpResponse> getInvoices(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) InvoiceStatus status,
            @RequestParam(value = "search", required = false) String search) {
        Page<InvoiceResponse> pageData = invoiceService.getInvoices(page, size, status, search);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", pageData))
                        .message("Lấy danh sách hóa đơn thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:INVOICE')")
    public ResponseEntity<HttpResponse> getInvoice(@PathVariable("id") Long id) {
        InvoiceResponse invoice = invoiceService.getInvoiceById(id);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("invoice", invoice))
                        .message("Lấy thông tin chi tiết hóa đơn thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PatchMapping("/{id}/issue")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','ACCOUNTANT') or hasAuthority('ISSUE:INVOICE')")
    public ResponseEntity<HttpResponse> issueInvoice(
            @PathVariable("id") Long id,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        InvoiceResponse invoice = invoiceService.issueInvoice(id, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("invoice", invoice))
                        .message("Phát hành hóa đơn thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','ACCOUNTANT')")
    public ResponseEntity<HttpResponse> cancelInvoice(
            @PathVariable("id") Long id,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        InvoiceResponse invoice = invoiceService.cancelInvoice(id, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("invoice", invoice))
                        .message("Hủy hóa đơn thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/debt-report")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:INVOICE')")
    public ResponseEntity<HttpResponse> getDebtReport() {
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("debtReport", invoiceService.getDebtReport()))
                        .message("Lấy báo cáo công nợ thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PostMapping("/customer/{customerId}/send-reminder")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','ACCOUNTANT')")
    public ResponseEntity<HttpResponse> sendDebtReminder(
            @PathVariable("customerId") Long customerId,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        invoiceService.sendDebtReminder(customerId, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .message("Gửi email nhắc nợ tới khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PostMapping("/trigger-dunning-job")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','ACCOUNTANT')")
    public ResponseEntity<HttpResponse> triggerDunningJob() {
        DunningBatchResult result = dunningScheduledService.executeDunningJob();
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("dunningResult", result))
                        .message("Kích hoạt tiến trình quét hóa đơn & nhắc nợ Dunning thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PostMapping("/trigger-auto-billing")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','ACCOUNTANT') or hasAuthority('ISSUE:INVOICE')")
    public ResponseEntity<HttpResponse> triggerAutoBilling(
            @RequestParam(value = "autoIssue", defaultValue = "false") boolean autoIssue,
            @RequestParam(value = "asOfDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate,
            Authentication authentication) {
        User authenticatedUser = authentication != null && authentication.getPrincipal() instanceof User
                ? (User) authentication.getPrincipal()
                : null;
        AutoBillingBatchResult result = autoBillingService.executeAutoBilling(asOfDate, autoIssue, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("billingResult", result))
                        .message("Kích hoạt tiến trình chốt cước tự động thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:INVOICE')")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable("id") Long id) {
        InvoiceResponse invoice = invoiceService.getInvoiceById(id);
        byte[] pdfBytes = invoicePdfService.generateInvoicePdf(id);
        String filename = "Hoa_don_" + invoice.getInvoiceNumber() + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build());
        headers.setContentLength(pdfBytes.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }
}
