package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.dto.request.SubscriptionCreateRequest;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.ServiceRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.SubscriptionService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final CustomerRepository customerRepository;
    private final ServiceRepository serviceRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final vn.java.b2bsystem.service.AuditLogService auditLogService;

    @Override
    public Subscription createSubscription(SubscriptionCreateRequest form, User authenticatedUser) {
        Customer customer = customerRepository.findById(form.getCustomerId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ApiException("Không tìm thấy khách hàng với mã ID: " + form.getCustomerId()));

        vn.java.b2bsystem.entity.Service service = serviceRepository.findById(form.getServiceId())
                .orElseThrow(() -> new ApiException("Không tìm thấy dịch vụ với mã ID: " + form.getServiceId()));

        if (!service.isActive()) {
            throw new ApiException("Dịch vụ '" + service.getName() + "' hiện đang ngừng hoạt động.");
        }

        LocalDate startDate = form.getStartDate() != null ? form.getStartDate() : LocalDate.now();
        BigDecimal contractedPrice = form.getContractedPrice() != null ? form.getContractedPrice() : service.getPrice();
        LocalDate nextBillDate = calculateNextBillDate(startDate, form.getBillingCycle());

        Subscription subscription = Subscription.builder()
                .customer(customer)
                .service(service)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(form.getBillingCycle())
                .contractedPrice(contractedPrice)
                .startDate(startDate)
                .nextBillDate(nextBillDate)
                .createdBy(authenticatedUser)
                .build();

        Subscription savedSubscription = subscriptionRepository.save(subscription);

        if (customer.getStatus() == CustomerStatus.LEAD) {
            customer.setStatus(CustomerStatus.ACTIVE);
            customerRepository.save(customer);
        }

        logCustomerActivity(customer, authenticatedUser, "SUBSCRIPTION_CREATED",
                "Đăng ký dịch vụ '" + service.getName() + "' (" + form.getBillingCycle() + ")");

        auditLogService.logAction("Subscription", savedSubscription.getId().toString(), "CREATE", null,
                "Dịch vụ: " + service.getName() + " (" + form.getBillingCycle() + ")", authenticatedUser);

        return savedSubscription;
    }

    @Override
    @Transactional(readOnly = true)
    public Subscription getSubscriptionById(Long id) {
        return subscriptionRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy gói đăng ký với mã ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Subscription> getSubscriptions(int page, int size, SubscriptionStatus status) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
        if (status != null) {
            return subscriptionRepository.findByStatus(status, pageRequest);
        }
        return subscriptionRepository.findAll(pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Subscription> getSubscriptionsByCustomer(Long customerId) {
        return subscriptionRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Override
    public Subscription cancelSubscription(Long id, User authenticatedUser) {
        Subscription subscription = getSubscriptionById(id);
        if (subscription.getStatus() == SubscriptionStatus.CANCELLED) {
            throw new ApiException("Gói đăng ký này đã được hủy trước đó.");
        }

        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setEndDate(LocalDate.now());

        Subscription cancelledSubscription = subscriptionRepository.save(subscription);

        logCustomerActivity(subscription.getCustomer(), authenticatedUser, "SUBSCRIPTION_CANCELLED",
                "Hủy gói đăng ký cho dịch vụ '" + subscription.getService().getName() + "'");

        auditLogService.logAction("Subscription", cancelledSubscription.getId().toString(), "CANCEL",
                SubscriptionStatus.ACTIVE.name(), SubscriptionStatus.CANCELLED.name(), authenticatedUser);

        Customer customer = subscription.getCustomer();
        if (customer != null && customer.getStatus() != CustomerStatus.CHURNED
                && subscriptionRepository.countByCustomerIdAndStatus(customer.getId(), SubscriptionStatus.ACTIVE) == 0) {
            CustomerStatus oldCustomerStatus = customer.getStatus();
            customer.setStatus(CustomerStatus.CHURNED);
            customerRepository.save(customer);
            logCustomerActivity(customer, authenticatedUser, "AUTO_CHURNED_NO_ACTIVE_SUB",
                    "Khách hàng tự động chuyển sang CHURNED do không còn thuê bao ACTIVE nào.");
            auditLogService.logAction("Customer", customer.getId().toString(), "AUTO_CHURN",
                    oldCustomerStatus != null ? oldCustomerStatus.name() : "UNKNOWN",
                    CustomerStatus.CHURNED.name(), authenticatedUser);
        }

        return cancelledSubscription;
    }

    private LocalDate calculateNextBillDate(LocalDate startDate, BillingCycle billingCycle) {
        switch (billingCycle) {
            case MONTHLY:
                return startDate.plusMonths(1);
            case QUARTERLY:
                return startDate.plusMonths(3);
            case YEARLY:
                return startDate.plusYears(1);
            default:
                return startDate.plusMonths(1);
        }
    }

    private void logCustomerActivity(Customer customer, User user, String action, String notes) {
        CustomerActivity activity = CustomerActivity.builder()
                .customer(customer)
                .user(user)
                .action(action)
                .notes(notes)
                .build();
        customerActivityRepository.save(activity);
    }
}