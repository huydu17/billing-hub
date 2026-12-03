package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.CustomerActivityResponse;
import vn.java.b2bsystem.dto.response.CustomerResponse;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;

public class CustomerDTOMapper {

    public static CustomerResponse fromCustomer(Customer customer) {
        if (customer == null) return null;
        return CustomerResponse.builder()
                .id(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .type(customer.getType())
                .status(customer.getStatus())
                .isDeleted(customer.isDeleted())
                .deletedAt(customer.getDeletedAt())
                .createdAt(customer.getCreatedAt())
                .createdBy(UserSummaryDTOMapper.fromUser(customer.getCreatedBy()))
                .build();
    }

    public static CustomerActivityResponse.CustomerSummary toCustomerSummary(Customer customer) {
        if (customer == null) return null;
        return CustomerActivityResponse.CustomerSummary.builder()
                .id(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .build();
    }

    public static CustomerActivityResponse fromActivity(CustomerActivity activity) {
        if (activity == null) return null;
        return CustomerActivityResponse.builder()
                .id(activity.getId())
                .customer(toCustomerSummary(activity.getCustomer()))
                .user(UserSummaryDTOMapper.fromUser(activity.getUser()))
                .action(activity.getAction())
                .notes(activity.getNotes())
                .createdAt(activity.getCreatedAt())
                .build();
    }
}
