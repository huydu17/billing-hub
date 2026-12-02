package vn.java.b2bsystem.service;

import org.springframework.data.domain.Page;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.dto.request.CustomerCreateRequest;
import vn.java.b2bsystem.dto.request.CustomerUpdateRequest;

import java.util.List;

public interface CustomerService {
    Customer createCustomer(CustomerCreateRequest form, User authenticatedUser);
    Customer updateCustomer(Long id, CustomerUpdateRequest form, User authenticatedUser);
    Customer updateCustomerStatus(Long id, CustomerStatus status, User authenticatedUser);
    Customer getCustomerById(Long id);
    Page<Customer> getCustomers(int page, int size, String search);
    void deleteCustomer(Long id, User authenticatedUser);
    List<CustomerActivity> getCustomerActivities(Long customerId);
    Page<CustomerActivity> getAllCustomerActivities(int page, int size);
    CustomerActivity createCustomerActivity(Long customerId, String action, String notes, User authenticatedUser);
}
