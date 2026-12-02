package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.PaymentResponse;
import vn.java.b2bsystem.entity.Payment;

public class PaymentDTOMapper {

    public static PaymentResponse fromPayment(Payment payment) {
        if (payment == null) return null;

        String recordedByName = null;
        if (payment.getRecordedBy() != null) {
            recordedByName = (payment.getRecordedBy().getLastName() != null ? payment.getRecordedBy().getLastName() + " " : "")
                    + (payment.getRecordedBy().getFirstName() != null ? payment.getRecordedBy().getFirstName() : "");
            recordedByName = recordedByName.trim();
        }

        return PaymentResponse.builder()
                .id(payment.getId())
                .invoiceId(payment.getInvoice() != null ? payment.getInvoice().getId() : null)
                .invoiceNumber(payment.getInvoice() != null ? payment.getInvoice().getInvoiceNumber() : null)
                .customerId(payment.getInvoice() != null && payment.getInvoice().getCustomer() != null ? payment.getInvoice().getCustomer().getId() : null)
                .customerName(payment.getInvoice() != null && payment.getInvoice().getCustomer() != null ? payment.getInvoice().getCustomer().getName() : null)
                .invoiceTotalAmount(payment.getInvoice() != null ? payment.getInvoice().getTotalAmount() : null)
                .amount(payment.getAmount())
                .method(payment.getMethod())
                .status(payment.getStatus())
                .referenceCode(payment.getReferenceCode())
                .notes(payment.getNotes())
                .paidAt(payment.getPaidAt())
                .recordedByName(recordedByName)
                .invoiceStatusAfterPayment(payment.getInvoice() != null ? payment.getInvoice().getStatus() : null)
                .build();
    }
}

