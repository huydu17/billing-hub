package vn.java.b2bsystem.service;

import org.springframework.data.domain.Page;
import vn.java.b2bsystem.dto.request.PaymentCreateRequest;
import vn.java.b2bsystem.dto.response.PaymentResponse;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.PaymentStatus;

import java.util.List;

public interface PaymentService {
    PaymentResponse createPayment(PaymentCreateRequest form, User authenticatedUser);

    Page<PaymentResponse> getPayments(int page, int size, PaymentStatus status, String search);

    PaymentResponse getPaymentById(Long id);

    List<PaymentResponse> getPaymentsByInvoice(Long invoiceId);
}

