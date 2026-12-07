package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.request.PaymentCreateRequest;
import vn.java.b2bsystem.dto.response.PaymentResponse;
import vn.java.b2bsystem.dtomapper.PaymentDTOMapper;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.Payment;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.PaymentRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.PaymentService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final AuditLogService auditLogService;

    @Override
    public PaymentResponse createPayment(PaymentCreateRequest form, User authenticatedUser) {
        Invoice invoice = invoiceRepository.findById(form.getInvoiceId())
                .orElseThrow(() -> new ApiException("Không tìm thấy hóa đơn với mã ID: " + form.getInvoiceId()));

        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            throw new ApiException("Hóa đơn đang ở trạng thái Bản nháp. Vui lòng phát hành hóa đơn trước khi ghi nhận thanh toán.");
        }

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new ApiException("Không thể ghi nhận thanh toán cho hóa đơn đã bị hủy.");
        }

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new ApiException("Hóa đơn này đã được thanh toán hoàn tất trước đó.");
        }

        // Tính số tiền đã thanh toán trước đó
        BigDecimal alreadyPaid = paymentRepository.sumAmountByInvoiceIdAndStatus(invoice.getId(), PaymentStatus.CONFIRMED);
        BigDecimal remainingDebt = invoice.getTotalAmount().subtract(alreadyPaid).max(BigDecimal.ZERO);

        if (form.getAmount().compareTo(remainingDebt) > 0) {
            throw new ApiException("Số tiền thanh toán (" + form.getAmount().toPlainString() + 
                    " VNĐ) vượt quá số tiền còn nợ của hóa đơn (" + remainingDebt.toPlainString() + " VNĐ).");
        }

        Payment payment = Payment.builder()
                .invoice(invoice)
                .amount(form.getAmount())
                .method(form.getMethod())
                .status(PaymentStatus.CONFIRMED)
                .referenceCode(form.getReferenceCode())
                .notes(form.getNotes())
                .paidAt(LocalDateTime.now())
                .recordedBy(authenticatedUser)
                .build();

        Payment savedPayment = paymentRepository.save(payment);

        // Tự động đối soát gạch nợ (Reconciliation)
        BigDecimal totalPaidNow = alreadyPaid.add(form.getAmount());
        if (totalPaidNow.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoiceRepository.save(invoice);
            log.info("Hóa đơn {} đã được thanh toán hoàn tất (Tổng trả: {} VNĐ) và tự động chuyển sang trạng thái PAID.",
                    invoice.getInvoiceNumber(), totalPaidNow);
            reactivateCustomerIfEligible(invoice.getCustomer(), authenticatedUser, invoice.getInvoiceNumber());
        }

        log.info("Phiếu thu {} VNĐ cho hóa đơn {} đã được ghi nhận bởi {}", 
                form.getAmount(), invoice.getInvoiceNumber(), authenticatedUser.getEmail());

        auditLogService.logAction("Payment", savedPayment.getId().toString(), "CREATE", null, 
                form.getAmount().toPlainString() + " VNĐ cho HĐ " + invoice.getInvoiceNumber(), authenticatedUser);

        return PaymentDTOMapper.fromPayment(savedPayment);
    }

    private void reactivateCustomerIfEligible(Customer customer, User actor, String invoiceNumber) {
        if (customer == null || customer.getStatus() != CustomerStatus.SUSPENDED
                || customerRepository == null || subscriptionRepository == null) {
            return;
        }
        boolean hasOtherOverdue = invoiceRepository.existsByCustomerIdAndStatus(customer.getId(), InvoiceStatus.OVERDUE);
        long activeSubs = subscriptionRepository.countByCustomerIdAndStatus(customer.getId(), SubscriptionStatus.ACTIVE);
        if (!hasOtherOverdue) {
            CustomerStatus targetStatus = activeSubs > 0 ? CustomerStatus.ACTIVE : CustomerStatus.CHURNED;
            customer.setStatus(targetStatus);
            customerRepository.save(customer);
            log.info("Khách hàng {} đã được tự động chuyển SUSPENDED -> {} sau khi thanh toán hóa đơn {}.",
                    customer.getName(), targetStatus, invoiceNumber);
            if (customerActivityRepository != null && actor != null) {
                customerActivityRepository.save(CustomerActivity.builder()
                        .customer(customer)
                        .user(actor)
                        .action("AUTO_REACTIVATED_PAID")
                        .notes("Hệ thống tự động chuyển trạng thái SUSPENDED -> " + targetStatus + " sau khi thanh toán đủ hóa đơn " + invoiceNumber)
                        .build());
            }
            auditLogService.logAction("Customer", customer.getId().toString(), "AUTO_REACTIVATE",
                    CustomerStatus.SUSPENDED.name(), targetStatus.name(), actor);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponse> getPayments(int page, int size, PaymentStatus status, String search) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "paidAt"));
        String searchParam = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        return paymentRepository.searchPayments(status, searchParam, pageRequest)
                .map(PaymentDTOMapper::fromPayment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy phiếu thu với mã ID: " + id));
        return PaymentDTOMapper.fromPayment(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByInvoice(Long invoiceId) {
        return paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId).stream()
                .map(PaymentDTOMapper::fromPayment)
                .collect(Collectors.toList());
    }
}

