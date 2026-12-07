package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.dto.request.CustomerCreateRequest;
import vn.java.b2bsystem.dto.request.CustomerUpdateRequest;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.CustomerService;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final InvoiceRepository invoiceRepository;
    private final AuditLogService auditLogService;

    @Override
    public Customer createCustomer(CustomerCreateRequest form, User authenticatedUser) {
        if (customerRepository.existsByEmailAndIsDeletedFalse(form.getEmail())) {
            throw new ApiException("Khách hàng với email " + form.getEmail() + " đã tồn tại.");
        }

        CustomerStatus status = form.getStatus() != null ? form.getStatus() : CustomerStatus.LEAD;

        Customer customer = Customer.builder()
                .name(form.getName())
                .email(form.getEmail())
                .phone(form.getPhone())
                .address(form.getAddress())
                .type(form.getType())
                .status(status)
                .isDeleted(false)
                .createdBy(authenticatedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);
        logActivity(savedCustomer, authenticatedUser, "CUSTOMER_CREATED", "Khách hàng được tạo với trạng thái ban đầu: " + status);
        auditLogService.logAction("Customer", savedCustomer.getId().toString(), "CREATE", null, savedCustomer.getName(), authenticatedUser);
        return savedCustomer;
    }

    @Override
    public Customer updateCustomer(Long id, CustomerUpdateRequest form, User authenticatedUser) {
        Customer customer = getCustomerById(id);

        if (!customer.getEmail().equalsIgnoreCase(form.getEmail()) && customerRepository.existsByEmailAndIsDeletedFalse(form.getEmail())) {
            throw new ApiException("Email " + form.getEmail() + " đã được sử dụng bởi khách hàng khác.");
        }

        CustomerStatus oldStatus = customer.getStatus();
        String oldVal = customer.getName() + " (" + customer.getEmail() + ")";
        if (form.getStatus() != null && form.getStatus() != oldStatus) {
            validateStatusTransition(customer, form.getStatus());
            customer.setStatus(form.getStatus());
        }
        customer.setName(form.getName());
        customer.setEmail(form.getEmail());
        customer.setPhone(form.getPhone());
        customer.setAddress(form.getAddress());
        customer.setType(form.getType());

        Customer updatedCustomer = customerRepository.save(customer);
        logActivity(updatedCustomer, authenticatedUser, "CUSTOMER_UPDATED", "Thông tin khách hàng đã được cập nhật.");
        if (form.getStatus() != null && form.getStatus() != oldStatus) {
            logActivity(updatedCustomer, authenticatedUser, "STATUS_CHANGED", "Trạng thái thay đổi từ " + oldStatus + " sang " + form.getStatus());
            auditLogService.logAction("Customer", id.toString(), "STATUS_CHANGE", oldStatus.name(), form.getStatus().name(), authenticatedUser);
        }
        auditLogService.logAction("Customer", id.toString(), "UPDATE", oldVal, updatedCustomer.getName() + " (" + updatedCustomer.getEmail() + ")", authenticatedUser);
        return updatedCustomer;
    }

    @Override
    public Customer updateCustomerStatus(Long id, CustomerStatus status, User authenticatedUser) {
        Customer customer = getCustomerById(id);
        CustomerStatus oldStatus = customer.getStatus();
        if (oldStatus == status) {
            return customer;
        }
        validateStatusTransition(customer, status);
        customer.setStatus(status);

        Customer updatedCustomer = customerRepository.save(customer);
        logActivity(updatedCustomer, authenticatedUser, "STATUS_CHANGED", "Trạng thái thay đổi từ " + oldStatus + " sang " + status);
        auditLogService.logAction("Customer", id.toString(), "STATUS_CHANGE", oldStatus.name(), status.name(), authenticatedUser);
        return updatedCustomer;
    }

    @Override
    @Transactional(readOnly = true)
    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ApiException("Không tìm thấy khách hàng với mã ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Customer> getCustomers(int page, int size, String search) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
        if (StringUtils.hasText(search)) {
            return customerRepository.findByNameContainingIgnoreCaseAndIsDeletedFalse(search.trim(), pageRequest);
        }
        return customerRepository.findByIsDeletedFalse(pageRequest);
    }

    @Override
    public void deleteCustomer(Long id, User authenticatedUser) {
        Customer customer = getCustomerById(id);
        long activeSubs = subscriptionRepository.countByCustomerIdAndStatus(id, SubscriptionStatus.ACTIVE);
        if (activeSubs > 0) {
            throw new ApiException("Không thể xóa khách hàng đang còn " + activeSubs + " thuê bao hoạt động. Vui lòng hủy toàn bộ thuê bao trước.");
        }
        boolean hasUnpaidInvoices = invoiceRepository.existsByCustomerIdAndStatus(id, InvoiceStatus.ISSUED)
                || invoiceRepository.existsByCustomerIdAndStatus(id, InvoiceStatus.OVERDUE);
        if (hasUnpaidInvoices) {
            throw new ApiException("Không thể xóa khách hàng đang còn hóa đơn chưa thanh toán hoặc quá hạn.");
        }

        customer.setDeleted(true);
        customer.setDeletedAt(LocalDateTime.now());
        if (customer.getEmail() != null) {
            customer.setDeletedEmail(customer.getEmail());
            customer.setEmail(null);
        }
        customerRepository.save(customer);
        logActivity(customer, authenticatedUser, "CUSTOMER_DELETED", "Customer soft deleted.");
        auditLogService.logAction("Customer", id.toString(), "DELETE", customer.getName(), "DELETED", authenticatedUser);
    }

    private void validateStatusTransition(Customer customer, CustomerStatus newStatus) {
        long activeSubs = subscriptionRepository.countByCustomerIdAndStatus(customer.getId(), SubscriptionStatus.ACTIVE);
        if (newStatus == CustomerStatus.CHURNED && activeSubs > 0) {
            throw new ApiException("Khách hàng vẫn còn " + activeSubs + " thuê bao đang hoạt động. Vui lòng hủy các thuê bao trước khi chuyển sang Ngừng sử dụng.");
        }
        if (newStatus == CustomerStatus.LEAD && activeSubs > 0) {
            throw new ApiException("Khách hàng đang có " + activeSubs + " thuê bao hoạt động, không thể chuyển về trạng thái Tiềm năng.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerActivity> getCustomerActivities(Long customerId) {
        getCustomerById(customerId);
        return customerActivityRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerActivity> getAllCustomerActivities(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return customerActivityRepository.findAllByOrderByCreatedAtDesc(pageRequest);
    }

    @Override
    public CustomerActivity createCustomerActivity(Long customerId, String action, String notes, User authenticatedUser) {
        Customer customer = getCustomerById(customerId);
        CustomerActivity activity = CustomerActivity.builder()
                .customer(customer)
                .user(authenticatedUser)
                .action(action)
                .notes(notes)
                .build();
        return customerActivityRepository.save(activity);
    }

    private void logActivity(Customer customer, User user, String action, String notes) {
        CustomerActivity activity = CustomerActivity.builder()
                .customer(customer)
                .user(user)
                .action(action)
                .notes(notes)
                .build();
        customerActivityRepository.save(activity);
    }
}
