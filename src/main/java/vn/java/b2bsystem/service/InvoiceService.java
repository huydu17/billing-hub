package vn.java.b2bsystem.service;

import org.springframework.data.domain.Page;
import vn.java.b2bsystem.dto.request.InvoiceCreateRequest;
import vn.java.b2bsystem.dto.response.CustomerDebtResponse;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.InvoiceStatus;

import java.util.List;

public interface InvoiceService {
    InvoiceResponse createInvoice(InvoiceCreateRequest form, User authenticatedUser);

    Page<InvoiceResponse> getInvoices(int page, int size, InvoiceStatus status, String search);

    InvoiceResponse getInvoiceById(Long id);

    InvoiceResponse getInvoiceByNumber(String invoiceNumber);

    InvoiceResponse issueInvoice(Long id, User authenticatedUser);

    InvoiceResponse cancelInvoice(Long id, User authenticatedUser);

    List<CustomerDebtResponse> getDebtReport();

    void sendDebtReminder(Long customerId, User authenticatedUser);
}
