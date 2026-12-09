package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.InvoiceItemResponse;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.InvoiceItem;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class InvoiceDTOMapper {

    public static InvoiceResponse fromInvoice(Invoice invoice) {
        if (invoice == null) return null;

        List<InvoiceItemResponse> itemResponses = Collections.emptyList();
        if (invoice.getItems() != null && !invoice.getItems().isEmpty()) {
            itemResponses = invoice.getItems().stream()
                    .map(InvoiceDTOMapper::fromInvoiceItem)
                    .collect(Collectors.toList());
        }

        String createdByName = null;
        if (invoice.getCreatedBy() != null) {
            createdByName = (invoice.getCreatedBy().getLastName() != null ? invoice.getCreatedBy().getLastName() + " " : "")
                    + (invoice.getCreatedBy().getFirstName() != null ? invoice.getCreatedBy().getFirstName() : "");
            createdByName = createdByName.trim();
        }

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .customerId(invoice.getCustomer() != null ? invoice.getCustomer().getId() : null)
                .customerName(invoice.getCustomer() != null ? invoice.getCustomer().getName() : null)
                .customerEmail(invoice.getCustomer() != null ? invoice.getCustomer().getEmail() : null)
                .customerPhone(invoice.getCustomer() != null ? invoice.getCustomer().getPhone() : null)
                .customerAddress(invoice.getCustomer() != null ? invoice.getCustomer().getAddress() : null)
                .subscriptionId(invoice.getSubscription() != null ? invoice.getSubscription().getId() : null)
                .billingPeriod(invoice.getBillingPeriod())
                .subtotal(invoice.getSubtotal())
                .discount(invoice.getDiscount())
                .taxRate(invoice.getTaxRate())
                .taxAmount(invoice.getTaxAmount())
                .totalAmount(invoice.getTotalAmount())
                .status(invoice.getStatus())
                .issueDate(invoice.getIssueDate())
                .dueDate(invoice.getDueDate())
                .notes(invoice.getNotes())
                .lastReminderSentAt(invoice.getLastReminderSentAt())
                .createdByName(createdByName)
                .createdAt(invoice.getCreatedAt())
                .items(itemResponses)
                .build();
    }

    public static InvoiceItemResponse fromInvoiceItem(InvoiceItem item) {
        if (item == null) return null;

        java.math.BigDecimal resolvedTaxRate = item.getTaxRate() != null
                ? item.getTaxRate()
                : (item.getService() != null ? item.getService().getTaxRate() : null);

        return InvoiceItemResponse.builder()
                .id(item.getId())
                .serviceId(item.getService() != null ? item.getService().getId() : null)
                .serviceName(item.getService() != null ? item.getService().getName() : null)
                .serviceDescription(item.getService() != null ? item.getService().getDescription() : null)
                .description(item.getDescription())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .amount(item.getAmount())
                .taxRate(resolvedTaxRate)
                .taxAmount(item.getTaxAmount())
                .build();
    }
}
