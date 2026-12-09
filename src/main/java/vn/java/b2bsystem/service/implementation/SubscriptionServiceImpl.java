package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.request.InvoiceCreateRequest;
import vn.java.b2bsystem.dto.request.InvoiceItemRequest;
import vn.java.b2bsystem.dto.request.SubscriptionCreateRequest;
import vn.java.b2bsystem.dto.request.SubscriptionItemRequest;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.SubscriptionItem;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.ServiceRepository;
import vn.java.b2bsystem.repository.SubscriptionItemRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.InvoiceService;
import vn.java.b2bsystem.service.SubscriptionService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionItemRepository subscriptionItemRepository;
    private final CustomerRepository customerRepository;
    private final ServiceRepository serviceRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final AuditLogService auditLogService;
    private final InvoiceService invoiceService;

    @Override
    public Subscription createSubscription(SubscriptionCreateRequest form, User authenticatedUser) {
        Customer customer = customerRepository.findById(form.getCustomerId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ApiException("Không tìm thấy khách hàng với mã ID: " + form.getCustomerId()));

        if (customer.getStatus() == CustomerStatus.SUSPENDED) {
            throw new ApiException("Khách hàng '" + customer.getName() + "' đang bị tạm ngưng do nợ quá hạn. Vui lòng thanh toán công nợ trước khi đăng ký thuê bao mới.");
        }

        LocalDate startDate = form.getStartDate() != null ? form.getStartDate() : LocalDate.now();
        if (form.getEndDate() != null && form.getEndDate().isBefore(startDate)) {
            throw new ApiException("Ngày hết hạn hợp đồng không được nhỏ hơn ngày bắt đầu hiệu lực.");
        }

        List<SubscriptionItemRequest> itemRequests = resolveItemRequests(form);
        List<SubscriptionItem> itemsToSave = new ArrayList<>();
        Set<Long> seenServiceIds = new HashSet<>();
        BigDecimal totalContractedPrice = BigDecimal.ZERO;
        vn.java.b2bsystem.entity.Service primaryService = null;

        for (SubscriptionItemRequest itemReq : itemRequests) {
            vn.java.b2bsystem.entity.Service service = serviceRepository.findById(itemReq.getServiceId())
                    .orElseThrow(() -> new ApiException("Không tìm thấy dịch vụ với mã ID: " + itemReq.getServiceId()));

            if (!service.isActive()) {
                throw new ApiException("Dịch vụ '" + service.getName() + "' hiện đang ngừng hoạt động.");
            }

            if (!seenServiceIds.add(service.getId())) {
                throw new ApiException("Dịch vụ '" + service.getName() + "' bị chọn trùng lặp trong cùng một hợp đồng thuê bao. Vui lòng tăng số lượng thay vì thêm dòng trùng.");
            }

            if (primaryService == null) {
                primaryService = service;
            }

            int quantity = (itemReq.getQuantity() != null && itemReq.getQuantity() > 0) ? itemReq.getQuantity() : 1;
            BigDecimal unitPrice = itemReq.getUnitPrice() != null ? itemReq.getUnitPrice() : service.getPrice();
            BigDecimal lineAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));
            totalContractedPrice = totalContractedPrice.add(lineAmount);

            itemsToSave.add(SubscriptionItem.builder()
                    .service(service)
                    .quantity(quantity)
                    .unitPrice(unitPrice)
                    .amount(lineAmount)
                    .build());
        }

        LocalDate nextBillDate = calculateNextBillDate(startDate, form.getBillingCycle());

        Subscription subscription = Subscription.builder()
                .customer(customer)
                .service(primaryService)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(form.getBillingCycle())
                .contractedPrice(totalContractedPrice)
                .startDate(startDate)
                .endDate(form.getEndDate())
                .nextBillDate(nextBillDate)
                .createdBy(authenticatedUser)
                .build();

        Subscription savedSubscription = subscriptionRepository.save(subscription);

        for (SubscriptionItem item : itemsToSave) {
            item.setSubscription(savedSubscription);
            subscriptionItemRepository.save(item);
        }
        savedSubscription.setItems(itemsToSave);

        if (customer.getStatus() == CustomerStatus.LEAD || customer.getStatus() == CustomerStatus.CHURNED) {
            CustomerStatus previousStatus = customer.getStatus();
            customer.setStatus(CustomerStatus.ACTIVE);
            customerRepository.save(customer);
            if (previousStatus == CustomerStatus.CHURNED) {
                logCustomerActivity(customer, authenticatedUser, "CUSTOMER_REACTIVATED",
                        "Khách hàng quay lại đăng ký thuê bao mới — tự động kích hoạt lại trạng thái Đang hoạt động.");
                auditLogService.logAction("Customer", customer.getId().toString(), "WIN_BACK",
                        CustomerStatus.CHURNED.name(), CustomerStatus.ACTIVE.name(), authenticatedUser);
            }
        }

        String cycleLabel = translateCycle(form.getBillingCycle());
        String summary = buildItemsSummary(itemsToSave, primaryService);
        logCustomerActivity(customer, authenticatedUser, "SUBSCRIPTION_CREATED",
                "Đăng ký thuê bao (" + cycleLabel + "): " + summary);

        auditLogService.logAction("Subscription", savedSubscription.getId().toString(), "CREATE", null,
                summary + " | Chu kỳ: " + cycleLabel + " | Tổng/kỳ: " + totalContractedPrice.toPlainString(),
                authenticatedUser);

        // Nếu chọn Trả trước: tự động sinh hóa đơn kỳ đầu tiên ngay lập tức
        if (Boolean.TRUE.equals(form.getGenerateFirstInvoice())) {
            String firstBillingPeriod = resolveFirstBillingPeriod(startDate, form.getBillingCycle());
            List<InvoiceItemRequest> invoiceItems = itemsToSave.stream().map(si -> {
                InvoiceItemRequest req = new InvoiceItemRequest();
                req.setServiceId(si.getService() != null ? si.getService().getId() : null);
                String svcName = si.getService() != null ? si.getService().getName() : "Dịch vụ doanh nghiệp";
                req.setDescription(String.format("%s — Kỳ cước đầu %s (%s)", svcName, firstBillingPeriod, cycleLabel));
                req.setQuantity(si.getQuantity());
                req.setUnitPrice(si.getUnitPrice());
                req.setTaxRate(si.getService() != null ? si.getService().getTaxRate() : null);
                return req;
            }).collect(Collectors.toList());

            InvoiceCreateRequest invoiceRequest = new InvoiceCreateRequest();
            invoiceRequest.setCustomerId(customer.getId());
            invoiceRequest.setSubscriptionId(savedSubscription.getId());
            invoiceRequest.setBillingPeriod(firstBillingPeriod);
            invoiceRequest.setDiscount(BigDecimal.ZERO);
            invoiceRequest.setIssueDate(startDate);
            invoiceRequest.setDueDate(startDate.plusDays(15));
            invoiceRequest.setStatus(InvoiceStatus.DRAFT);
            invoiceRequest.setNotes("Hóa đơn kỳ đầu (Trả trước) — Hợp đồng thuê bao #" + savedSubscription.getId()
                    + " (" + cycleLabel + ")");
            invoiceRequest.setItems(invoiceItems);

            InvoiceResponse initialInvoice = invoiceService.createInvoice(invoiceRequest, authenticatedUser);
            if (Boolean.TRUE.equals(form.getIssueFirstInvoiceImmediately())) {
                initialInvoice = invoiceService.issueInvoice(initialInvoice.getId(), authenticatedUser);
            }
            savedSubscription.setInitialInvoiceId(initialInvoice.getId());
            savedSubscription.setInitialInvoiceNumber(initialInvoice.getInvoiceNumber());
        }

        return savedSubscription;
    }

    private String resolveFirstBillingPeriod(LocalDate startDate, BillingCycle cycle) {
        if (cycle == BillingCycle.YEARLY) {
            return String.valueOf(startDate.getYear());
        }
        if (cycle == BillingCycle.QUARTERLY) {
            int quarter = ((startDate.getMonthValue() - 1) / 3) + 1;
            return String.format("Q%d/%d", quarter, startDate.getYear());
        }
        return startDate.format(DateTimeFormatter.ofPattern("MM/yyyy"));
    }

    private String translateCycle(BillingCycle cycle) {
        if (cycle == null) return "";
        return switch (cycle) {
            case MONTHLY -> "Hàng tháng";
            case QUARTERLY -> "Hàng quý";
            case YEARLY -> "Hàng năm";
        };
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

        String summary = buildItemsSummary(subscription.getItems(), subscription.getService());
        logCustomerActivity(subscription.getCustomer(), authenticatedUser, "SUBSCRIPTION_CANCELLED",
                "Hủy gói thuê bao: " + summary);

        auditLogService.logAction("Subscription", cancelledSubscription.getId().toString(), "CANCEL",
                SubscriptionStatus.ACTIVE.name(), SubscriptionStatus.CANCELLED.name(), authenticatedUser);

        Customer customer = subscription.getCustomer();
        if (customer != null && customer.getStatus() != CustomerStatus.CHURNED
                && subscriptionRepository.countByCustomerIdAndStatus(customer.getId(), SubscriptionStatus.ACTIVE) == 0) {
            CustomerStatus oldCustomerStatus = customer.getStatus();
            customer.setStatus(CustomerStatus.CHURNED);
            customerRepository.save(customer);
            logCustomerActivity(customer, authenticatedUser, "AUTO_CHURNED_NO_ACTIVE_SUB",
                    "Khách hàng tự động chuyển sang Ngừng sử dụng do không còn thuê bao nào đang hoạt động.");
            auditLogService.logAction("Customer", customer.getId().toString(), "AUTO_CHURN",
                    oldCustomerStatus != null ? oldCustomerStatus.name() : "UNKNOWN",
                    CustomerStatus.CHURNED.name(), authenticatedUser);
        }

        return cancelledSubscription;
    }

    private List<SubscriptionItemRequest> resolveItemRequests(SubscriptionCreateRequest form) {
        if (form.getItems() != null && !form.getItems().isEmpty()) {
            return form.getItems();
        }
        if (form.getServiceId() != null) {
            SubscriptionItemRequest legacyItem = new SubscriptionItemRequest();
            legacyItem.setServiceId(form.getServiceId());
            legacyItem.setQuantity(1);
            legacyItem.setUnitPrice(form.getContractedPrice());
            return List.of(legacyItem);
        }
        throw new ApiException("Thuê bao phải có ít nhất một dịch vụ.");
    }

    private String buildItemsSummary(List<SubscriptionItem> items, vn.java.b2bsystem.entity.Service fallbackService) {
        if (items != null && !items.isEmpty()) {
            return items.stream()
                    .map(i -> (i.getService() != null ? i.getService().getName() : "Dịch vụ") + " x" + i.getQuantity())
                    .collect(Collectors.joining(", "));
        }
        return fallbackService != null ? fallbackService.getName() : "Dịch vụ B2B";
    }

    private LocalDate calculateNextBillDate(LocalDate startDate, BillingCycle billingCycle) {
        return switch (billingCycle) {
            case MONTHLY -> startDate.plusMonths(1);
            case QUARTERLY -> startDate.plusMonths(3);
            case YEARLY -> startDate.plusYears(1);
        };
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
