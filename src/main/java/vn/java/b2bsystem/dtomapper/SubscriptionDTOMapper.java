package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.SubscriptionResponse;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.Subscription;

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

    public static SubscriptionResponse fromSubscription(Subscription subscription) {
        if (subscription == null) return null;
        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .customerId(subscription.getCustomer() != null ? subscription.getCustomer().getId() : null)
                .customerName(subscription.getCustomer() != null ? subscription.getCustomer().getName() : null)
                .serviceId(subscription.getService() != null ? subscription.getService().getId() : null)
                .serviceName(subscription.getService() != null ? subscription.getService().getName() : null)
                .customer(CustomerDTOMapper.toCustomerSummary(subscription.getCustomer()))
                .service(toServiceSummary(subscription.getService()))
                .status(subscription.getStatus())
                .billingCycle(subscription.getBillingCycle())
                .contractedPrice(subscription.getContractedPrice())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .nextBillDate(subscription.getNextBillDate())
                .createdBy(UserSummaryDTOMapper.fromUser(subscription.getCreatedBy()))
                .createdAt(subscription.getCreatedAt())
                .updatedAt(subscription.getUpdatedAt())
                .build();
    }
}
