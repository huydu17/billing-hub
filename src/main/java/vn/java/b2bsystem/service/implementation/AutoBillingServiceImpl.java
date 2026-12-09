package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.response.AutoBillingBatchResult;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.InvoiceItem;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.SubscriptionItem;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.InvoiceItemRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.AutoBillingService;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.InvoicePdfService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AutoBillingServiceImpl implements AutoBillingService {

    private final SubscriptionRepository subscriptionRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final InvoicePdfService invoicePdfService;
    private final EmailService emailService;

    @Value("${billing.auto-invoicing.enabled:true}")
    private boolean autoInvoicingEnabled;

    @Value("${billing.auto-invoicing.auto-issue:true}")
    private boolean scheduledAutoIssue;

    @Scheduled(cron = "${billing.auto-invoicing.cron:0 0 1 * * ?}")
    @Transactional
    public void runScheduledAutoBillingJob() {
        if (!autoInvoicingEnabled) {
            log.debug("Auto-Invoicing Cronjob đang tắt (billing.auto-invoicing.enabled=false).");
            return;
        }
        log.info(">>> [CRONJOB] Bắt đầu tiến trình chốt cước tự động (Auto-Invoicing)...");
        AutoBillingBatchResult result = executeAutoBilling(LocalDate.now(), scheduledAutoIssue, null);
        log.info(">>> [CRONJOB] Hoàn tất Auto-Invoicing: Quét {}, Tạo mới {}, Đã phát hành & gửi email {}, Bỏ qua trùng kỳ {}, Bỏ qua KH ngừng {}, Lỗi {}",
                result.getScannedSubscriptionsCount(),
                result.getGeneratedInvoicesCount(),
                result.getIssuedAndEmailedCount(),
                result.getSkippedAlreadyBilledCount(),
                result.getSkippedInactiveCustomerCount(),
                result.getFailedCount());
    }

    @Override
    @Transactional
    public AutoBillingBatchResult executeAutoBilling(LocalDate asOfDate, boolean autoIssue, User triggeredBy) {
        LocalDate targetDate = asOfDate != null ? asOfDate : LocalDate.now();
        List<Subscription> dueSubscriptions = subscriptionRepository
                .findByStatusAndNextBillDateLessThanEqual(SubscriptionStatus.ACTIVE, targetDate);

        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);
        BigDecimal defaultTaxRate = parseDefaultVat(setting);
        boolean autoSendEmail = setting == null || !Boolean.FALSE.equals(setting.getAutoSendEmail());

        User fallbackSystemUser = triggeredBy;
        if (fallbackSystemUser == null) {
            fallbackSystemUser = userRepository.findAll().stream().findFirst().orElse(null);
        }

        int generatedCount = 0;
        int issuedAndEmailedCount = 0;
        int skippedAlreadyBilledCount = 0;
        int skippedInactiveCustomerCount = 0;
        int failedCount = 0;
        List<String> generatedInvoiceNumbers = new ArrayList<>();
        List<String> details = new ArrayList<>();

        for (Subscription sub : dueSubscriptions) {
            try {
                Customer customer = sub.getCustomer();
                if (customer == null || customer.isDeleted()
                        || customer.getStatus() == CustomerStatus.SUSPENDED
                        || customer.getStatus() == CustomerStatus.CHURNED) {
                    skippedInactiveCustomerCount++;
                    details.add(String.format("Bỏ qua HĐ thuê bao #%d: Khách hàng không ở trạng thái hoạt động (%s)",
                            sub.getId(), customer != null ? customer.getStatus() : "NULL"));
                    continue;
                }

                String billingPeriod = resolveBillingPeriod(sub.getNextBillDate(), sub.getBillingCycle());
                if (invoiceRepository.existsBySubscriptionIdAndBillingPeriod(sub.getId(), billingPeriod)) {
                    skippedAlreadyBilledCount++;
                    details.add(String.format("Bỏ qua HĐ thuê bao #%d (%s): Đã tồn tại hóa đơn kỳ %s",
                            sub.getId(), customer.getName(), billingPeriod));
                    continue;
                }

                User actor = triggeredBy != null ? triggeredBy
                        : (sub.getCreatedBy() != null ? sub.getCreatedBy() : fallbackSystemUser);

                BigDecimal subtotal = BigDecimal.ZERO;
                BigDecimal discount = BigDecimal.ZERO;
                BigDecimal taxAmount = BigDecimal.ZERO;
                BigDecimal primaryTaxRate = null;
                List<InvoiceItem> invoiceItemsToSave = new ArrayList<>();
                List<String> itemSummaries = new ArrayList<>();

                if (sub.getItems() != null && !sub.getItems().isEmpty()) {
                    for (SubscriptionItem subItem : sub.getItems()) {
                        int qty = (subItem.getQuantity() != null && subItem.getQuantity() > 0) ? subItem.getQuantity() : 1;
                        BigDecimal unitPrice = subItem.getUnitPrice() != null ? subItem.getUnitPrice() : BigDecimal.ZERO;
                        BigDecimal lineAmount = subItem.getAmount() != null
                                ? subItem.getAmount()
                                : unitPrice.multiply(BigDecimal.valueOf(qty));
                        BigDecimal itemTaxRate = (subItem.getService() != null && subItem.getService().getTaxRate() != null)
                                ? subItem.getService().getTaxRate()
                                : defaultTaxRate;
                        if (primaryTaxRate == null) {
                            primaryTaxRate = itemTaxRate;
                        }
                        BigDecimal itemTax = lineAmount.multiply(itemTaxRate)
                                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                        subtotal = subtotal.add(lineAmount);
                        taxAmount = taxAmount.add(itemTax);

                        String svcName = subItem.getService() != null ? subItem.getService().getName() : "Dịch vụ doanh nghiệp";
                        itemSummaries.add(svcName + " x" + qty);

                        invoiceItemsToSave.add(InvoiceItem.builder()
                                .service(subItem.getService())
                                .description(String.format("%s — Kỳ cước %s (%s)", svcName, billingPeriod, translateCycle(sub.getBillingCycle())))
                                .quantity(qty)
                                .unitPrice(unitPrice)
                                .amount(lineAmount)
                                .taxRate(itemTaxRate)
                                .taxAmount(itemTax)
                                .build());
                    }
                } else {
                    subtotal = sub.getContractedPrice() != null ? sub.getContractedPrice() : BigDecimal.ZERO;
                    primaryTaxRate = (sub.getService() != null && sub.getService().getTaxRate() != null)
                            ? sub.getService().getTaxRate()
                            : defaultTaxRate;
                    taxAmount = subtotal.multiply(primaryTaxRate)
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                    String svcName = sub.getService() != null ? sub.getService().getName() : "Dịch vụ doanh nghiệp";
                    itemSummaries.add(svcName);
                    invoiceItemsToSave.add(InvoiceItem.builder()
                            .service(sub.getService())
                            .description(String.format("%s — Kỳ cước %s (%s)", svcName, billingPeriod, translateCycle(sub.getBillingCycle())))
                            .quantity(1)
                            .unitPrice(subtotal)
                            .amount(subtotal)
                            .taxRate(primaryTaxRate)
                            .taxAmount(taxAmount)
                            .build());
                }

                BigDecimal taxRate = (subtotal.compareTo(BigDecimal.ZERO) > 0)
                        ? taxAmount.multiply(BigDecimal.valueOf(100)).divide(subtotal, 2, RoundingMode.HALF_UP)
                        : (primaryTaxRate != null ? primaryTaxRate : defaultTaxRate);
                BigDecimal totalAmount = subtotal.add(taxAmount);

                String invoiceNumber = generateUniqueInvoiceNumber(targetDate);
                InvoiceStatus status = autoIssue ? InvoiceStatus.ISSUED : InvoiceStatus.DRAFT;
                LocalDate dueDate = targetDate.plusDays(15);

                String serviceSummary = String.join(", ", itemSummaries);
                String notes = String.format("Hóa đơn chốt cước tự động kỳ %s — Gói: %s (%s)",
                        billingPeriod, serviceSummary, translateCycle(sub.getBillingCycle()));

                Invoice invoice = Invoice.builder()
                        .invoiceNumber(invoiceNumber)
                        .customer(customer)
                        .subscription(sub)
                        .subtotal(subtotal)
                        .discount(discount)
                        .taxRate(taxRate)
                        .taxAmount(taxAmount)
                        .totalAmount(totalAmount)
                        .status(status)
                        .billingPeriod(billingPeriod)
                        .issueDate(targetDate)
                        .dueDate(dueDate)
                        .notes(notes)
                        .createdBy(actor)
                        .build();

                Invoice savedInvoice = invoiceRepository.save(invoice);

                for (InvoiceItem item : invoiceItemsToSave) {
                    item.setInvoice(savedInvoice);
                    invoiceItemRepository.save(item);
                }
                savedInvoice.setItems(invoiceItemsToSave);

                // Cập nhật ngày chốt cước chu kỳ kế tiếp
                LocalDate nextBillDate = calculateNextBillDate(sub.getNextBillDate(), sub.getBillingCycle());
                sub.setNextBillDate(nextBillDate);
                if (sub.getEndDate() != null && nextBillDate.isAfter(sub.getEndDate())) {
                    sub.setStatus(SubscriptionStatus.EXPIRING);
                }
                subscriptionRepository.save(sub);

                // Ghi log Audit & CRM Activity
                auditLogService.logAction("Invoice", savedInvoice.getId().toString(), "AUTO_CREATE", null,
                        String.format("%s | Kỳ %s | %d dòng dịch vụ | Tổng: %s VNĐ | Trạng thái: %s",
                                invoiceNumber, billingPeriod, invoiceItemsToSave.size(), totalAmount.toPlainString(), status),
                        actor);

                recordCrmActivity(customer, actor, savedInvoice, serviceSummary, billingPeriod);

                generatedCount++;
                generatedInvoiceNumbers.add(invoiceNumber);

                // Nếu phát hành ngay -> render PDF & gửi Email cho khách hàng
                if (autoIssue && autoSendEmail && customer.getEmail() != null && !customer.getEmail().isBlank()) {
                    try {
                        byte[] pdfBytes = invoicePdfService.generateInvoicePdf(savedInvoice);
                        emailService.sendInvoiceIssuedEmail(savedInvoice, pdfBytes);
                        issuedAndEmailedCount++;
                        details.add(String.format("Đã tạo & phát hành + gửi email PDF hóa đơn %s cho %s (%s VNĐ)",
                                invoiceNumber, customer.getName(), totalAmount.toPlainString()));
                    } catch (Exception mailEx) {
                        log.warn("Đã tạo hóa đơn {} nhưng gửi email PDF thất bại: {}", invoiceNumber, mailEx.getMessage());
                        details.add(String.format("Đã tạo & phát hành hóa đơn %s cho %s (lỗi gửi email: %s)",
                                invoiceNumber, customer.getName(), mailEx.getMessage()));
                    }
                } else {
                    details.add(String.format("Đã tạo hóa đơn %s [%s] cho %s — Kỳ %s (%s VNĐ)",
                            invoiceNumber, status, customer.getName(), billingPeriod, totalAmount.toPlainString()));
                }
            } catch (Exception ex) {
                failedCount++;
                log.error("Lỗi khi chốt cước tự động cho thuê bao #{}: {}", sub.getId(), ex.getMessage(), ex);
                details.add(String.format("Lỗi thuê bao #%d: %s", sub.getId(), ex.getMessage()));
            }
        }

        return AutoBillingBatchResult.builder()
                .executionDate(targetDate)
                .autoIssued(autoIssue)
                .scannedSubscriptionsCount(dueSubscriptions.size())
                .generatedInvoicesCount(generatedCount)
                .issuedAndEmailedCount(issuedAndEmailedCount)
                .skippedAlreadyBilledCount(skippedAlreadyBilledCount)
                .skippedInactiveCustomerCount(skippedInactiveCustomerCount)
                .failedCount(failedCount)
                .generatedInvoiceNumbers(generatedInvoiceNumbers)
                .details(details)
                .build();
    }

    private String resolveBillingPeriod(LocalDate billDate, BillingCycle cycle) {
        LocalDate date = billDate != null ? billDate : LocalDate.now();
        if (cycle == BillingCycle.QUARTERLY) {
            int quarter = ((date.getMonthValue() - 1) / 3) + 1;
            return date.getYear() + "-Q" + quarter;
        }
        if (cycle == BillingCycle.YEARLY) {
            return String.valueOf(date.getYear());
        }
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM"));
    }

    private LocalDate calculateNextBillDate(LocalDate currentBillDate, BillingCycle cycle) {
        LocalDate base = currentBillDate != null ? currentBillDate : LocalDate.now();
        return switch (cycle) {
            case MONTHLY -> base.plusMonths(1);
            case QUARTERLY -> base.plusMonths(3);
            case YEARLY -> base.plusYears(1);
        };
    }

    private String translateCycle(BillingCycle cycle) {
        if (cycle == null) return "";
        return switch (cycle) {
            case MONTHLY -> "Hàng tháng";
            case QUARTERLY -> "Hàng quý";
            case YEARLY -> "Hàng năm";
        };
    }

    private BigDecimal parseDefaultVat(SystemSetting setting) {
        if (setting != null && setting.getDefaultVat() != null && !setting.getDefaultVat().isBlank()) {
            try {
                return new BigDecimal(setting.getDefaultVat().trim());
            } catch (NumberFormatException ignored) {
                log.warn("Giá trị defaultVat '{}' không hợp lệ, dùng mặc định 10%", setting.getDefaultVat());
            }
        }
        return BigDecimal.valueOf(10);
    }

    private String generateUniqueInvoiceNumber(LocalDate date) {
        String datePrefix = date.format(DateTimeFormatter.ofPattern("yyyyMM"));
        for (int i = 0; i < 15; i++) {
            int randomNum = (int) (Math.random() * 9000) + 1000;
            String invoiceNumber = "INV-" + datePrefix + "-" + randomNum;
            if (invoiceRepository.findByInvoiceNumber(invoiceNumber).isEmpty()) {
                return invoiceNumber;
            }
        }
        return "INV-" + datePrefix + "-" + (System.currentTimeMillis() % 10000);
    }

    private void recordCrmActivity(Customer customer, User actor, Invoice invoice, String serviceName, String billingPeriod) {
        if (customer == null || actor == null) return;
        try {
            CustomerActivity activity = CustomerActivity.builder()
                    .customer(customer)
                    .user(actor)
                    .action("AUTO_INVOICE_GENERATED")
                    .notes(String.format("Hệ thống tự động tạo hóa đơn %s (%s) cho dịch vụ '%s' kỳ %s. Tổng tiền: %s VNĐ.",
                            invoice.getInvoiceNumber(), invoice.getStatus(), serviceName, billingPeriod,
                            invoice.getTotalAmount().toPlainString()))
                    .build();
            customerActivityRepository.save(activity);
        } catch (Exception ex) {
            log.warn("Không thể ghi nhật ký CRM cho hóa đơn {}: {}", invoice.getInvoiceNumber(), ex.getMessage());
        }
    }
}
