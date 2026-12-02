package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.annotation.RateLimited;
import vn.java.b2bsystem.enumeration.RateLimitType;
import vn.java.b2bsystem.dto.request.PaymentCreateRequest;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dto.response.PaymentResponse;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.service.PaymentService;

import java.net.URI;
import java.util.List;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "4. Payments & Reconciliation", description = "Lập phiếu thu, Đối soát công nợ tự động")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @RateLimited(key = "create_payment", maxAttempts = 10, duration = 60, type = RateLimitType.IP, message = "Thao tác lập phiếu thu quá nhanh. Vui lòng thử lại sau giây lát.")
    public ResponseEntity<HttpResponse> createPayment(
            @RequestBody @Valid PaymentCreateRequest form,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        PaymentResponse payment = paymentService.createPayment(form, authenticatedUser);
        return ResponseEntity.created(URI.create("/api/v1/payments/" + payment.getId()))
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("payment", payment))
                        .message("Ghi nhận thanh toán thành công")
                        .status(CREATED)
                        .statusCode(CREATED.value())
                        .build());
    }

    @GetMapping
    public ResponseEntity<HttpResponse> getPayments(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) PaymentStatus status,
            @RequestParam(value = "search", required = false) String search) {
        Page<PaymentResponse> pageData = paymentService.getPayments(page, size, status, search);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", pageData))
                        .message("Lấy danh sách thanh toán thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<HttpResponse> getPayment(@PathVariable("id") Long id) {
        PaymentResponse payment = paymentService.getPaymentById(id);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("payment", payment))
                        .message("Lấy thông tin thanh toán thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<HttpResponse> getPaymentsByInvoice(@PathVariable("invoiceId") Long invoiceId) {
        List<PaymentResponse> list = paymentService.getPaymentsByInvoice(invoiceId);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("payments", list))
                        .message("Lấy lịch sử thanh toán của hóa đơn thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }
}

