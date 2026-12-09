package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.SubscriptionItemResponse;
import vn.java.b2bsystem.dto.response.SubscriptionResponse;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.SubscriptionItem;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class SubscriptionDTOMapper {

    public static SubscriptionResponse.ServiceSummary toServiceSummary(Service service) {
        if (service == null) return null;
        return SubscriptionResponse.ServiceSummary.builder()
                .id(service.getId())
                .name(service.getName())
                .price(service.getPrice())
                .taxRate(service.getTaxRate())
                .build();
    }

    public static SubscriptionItemResponse fromSubscriptionItem(SubscriptionItem item) {
        if (item == null) return null;
        return SubscriptionItemResponse.builder()
                .id(item.getId())
                .serviceId(item.getService() != null ? item.getService().getId() : null)
                .serviceName(item.getService() != null ? item.getService().getName() : null)
                .taxRate(item.getService() != null ? item.getService().getTaxRate() : null)
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .amount(item.getAmount())
                .build();
    }

    public static SubscriptionResponse fromSubscription(Subscription subscription) {
        if (subscription == null) return null;

        List<SubscriptionItemResponse> itemResponses = Collections.emptyList();
        if (subscription.getItems() != null && !subscription.getItems().isEmpty()) {
            itemResponses = subscription.getItems().stream()
                    .map(SubscriptionDTOMapper::fromSubscriptionItem)
                    .collect(Collectors.toList());
        } else if (subscription.getService() != null) {
            itemResponses = List.of(SubscriptionItemResponse.builder()
                    .serviceId(subscription.getService().getId())
                    .serviceName(subscription.getService().getName())
                    .taxRate(subscription.getService().getTaxRate())
                    .quantity(1)
                    .unitPrice(subscription.getContractedPrice())
                    .amount(subscription.getContractedPrice())
                    .build());
        }

        Service primaryService = subscription.getService();
        if (primaryService == null && subscription.getItems() != null && !subscription.getItems().isEmpty()) {
            primaryService = subscription.getItems().get(0).getService();
        }

        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .customerId(subscription.getCustomer() != null ? subscription.getCustomer().getId() : null)
                .customerName(subscription.getCustomer() != null ? subscription.getCustomer().getName() : null)
                .serviceId(primaryService != null ? primaryService.getId() : null)
                .serviceName(primaryService != null ? primaryService.getName() : null)
                .customer(CustomerDTOMapper.toCustomerSummary(subscription.getCustomer()))
                .service(toServiceSummary(primaryService))
                .items(itemResponses)
                .itemCount(itemResponses.size())
                .status(subscription.getStatus())
                .billingCycle(subscription.getBillingCycle())
                .contractedPrice(subscription.getContractedPrice())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .nextBillDate(subscription.getNextBillDate())
                .createdBy(UserSummaryDTOMapper.fromUser(subscription.getCreatedBy()))
                .createdAt(subscription.getCreatedAt())
                .updatedAt(subscription.getUpdatedAt())
                .initialInvoiceId(subscription.getInitialInvoiceId())
                .initialInvoiceNumber(subscription.getInitialInvoiceNumber())
                .build();
    }
}
