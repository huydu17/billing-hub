package vn.java.b2bsystem.service;

import vn.java.b2bsystem.entity.Invoice;

public interface InvoicePdfService {
    byte[] generateInvoicePdf(Long invoiceId);

    byte[] generateInvoicePdf(Invoice invoice);
}
