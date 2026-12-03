package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.response.DunningBatchResult;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.PaymentRepository;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.DunningScheduledService;
import vn.java.b2bsystem.service.EmailService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DunningScheduledServiceImpl implements DunningScheduledService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final AuditLogService auditLogService;

    @Value("${billing.dunning.suspend-after-days:7}")
    private int suspendAfterDays = 7;

    /**
     * Tự động chạy lúc 00:00 mỗi đêm (hoặc theo cấu hình cron trong application.yml)
     */
    @Scheduled(cron = "${billing.dunning.cron:0 0 0 * * ?}")
    @Transactional
    public void runScheduledDunningJob() {
        log.info(">>> [CRONJOB] Bắt đầu quét hóa đơn quá hạn và gửi nhắc nợ tự động (Dunning)...");
        DunningBatchResult result = executeDunningJob();
        log.info(">>> [CRONJOB] Hoàn thành Dunning Job. Kết quả: Quá hạn mới: {}, Email đã gửi: {}, Bỏ qua do đã gửi hôm nay: {}",
                result.getOverdueInvoicesCount(), result.getReminderEmailsSentCount(), result.getSkippedDueToAntiSpamCount());
    }

    @Override
    @Transactional
    public DunningBatchResult executeDunningJob() {
        LocalDate today = LocalDate.now();
        List<String> details = new ArrayList<>();
        int overdueCount = 0;
        int reminderSentCount = 0;
        int skippedCount = 0;
        int suspendedCount = 0;

        boolean autoSuspendEnabled = isAutoSuspendEnabled();
        int suspendThresholdDays = suspendAfterDays > 0 ? suspendAfterDays : 7;

        // ── 1. Quét chuyển hóa đơn ISSUED quá hạn sang OVERDUE ─────────────────
        List<Invoice> expiredInvoices = invoiceRepository.findByStatusAndDueDateLessThan(InvoiceStatus.ISSUED, today);
        for (Invoice invoice : expiredInvoices) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
            invoiceRepository.save(invoice);
            overdueCount++;
            String msg = String.format("Hóa đơn %s (Hạn: %s) đã quá hạn -> Chuyển sang trạng thái OVERDUE",
                    invoice.getInvoiceNumber(), invoice.getDueDate());
            log.info(msg);
            details.add(msg);
        }

        // ── 2. Quét gửi email nhắc nợ tự động (Dunning) theo các mốc thời gian ─
        List<Invoice> unpaidInvoices = invoiceRepository.findUnpaidInvoicesForDunning();
        for (Invoice invoice : unpaidInvoices) {
            if (invoice.getCustomer() == null || invoice.getCustomer().getEmail() == null) {
                continue;
            }

            // Tính số tiền còn nợ
            BigDecimal paid = paymentRepository.sumAmountByInvoiceIdAndStatus(invoice.getId(), PaymentStatus.CONFIRMED);
            BigDecimal paidAmount = paid != null ? paid : BigDecimal.ZERO;
            BigDecimal remaining = invoice.getTotalAmount().subtract(paidAmount);
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                continue; // Đã trả hết tiền
            }

            // Xác định mốc nhắc nợ
            String milestoneText = getMilestoneText(invoice.getDueDate(), today);
            if (milestoneText == null) {
                continue; // Không rơi vào các mốc cần gửi email hôm nay
            }

            // Cơ chế Anti-Spam: Mỗi hóa đơn tối đa 1 email nhắc nợ trong 1 ngày
            if (invoice.getLastReminderSentAt() != null && invoice.getLastReminderSentAt().toLocalDate().isEqual(today)) {
                skippedCount++;
                log.debug("Hóa đơn {} đã được gửi email hôm nay -> Bỏ qua chống spam", invoice.getInvoiceNumber());
                continue;
            }

            // Gửi email nhắc nợ
            emailService.sendInvoiceReminderEmail(
                    invoice.getCustomer().getName(),
                    invoice.getCustomer().getEmail(),
                    invoice.getInvoiceNumber(),
                    remaining.toPlainString(),
                    invoice.getDueDate().toString(),
                    milestoneText
            );

            // Cập nhật mốc thời gian gửi email
            invoice.setLastReminderSentAt(LocalDateTime.now());
            invoiceRepository.save(invoice);

            // Ghi nhật ký vào CRM (CustomerActivities)
            recordCrmActivity(invoice, milestoneText, remaining);

            reminderSentCount++;
            String sentMsg = String.format("Đã gửi email nhắc nợ cho hóa đơn %s (%s) tới: %s. Còn nợ: %s VNĐ",
                    invoice.getInvoiceNumber(), milestoneText, invoice.getCustomer().getEmail(), remaining);
            log.info(sentMsg);
            details.add(sentMsg);

            // ── 3. Auto-Suspend khách hàng nếu quá hạn vượt ngưỡng ───────────
            if (autoSuspendEnabled && invoice.getDueDate() != null) {
                long daysOverdue = ChronoUnit.DAYS.between(invoice.getDueDate(), today);
                Customer customer = invoice.getCustomer();
                if (daysOverdue >= suspendThresholdDays
                        && customer.getStatus() == CustomerStatus.ACTIVE
                        && customerRepository != null) {
                    customer.setStatus(CustomerStatus.SUSPENDED);
                    customerRepository.save(customer);
                    suspendedCount++;
                    recordAutoSuspendActivity(customer, invoice, daysOverdue);
                    String suspendMsg = String.format(
                            "Khách hàng %s tự động chuyển sang SUSPENDED do hóa đơn %s quá hạn %d ngày",
                            customer.getName(), invoice.getInvoiceNumber(), daysOverdue);
                    log.warn(suspendMsg);
                    details.add(suspendMsg);
                }
            }
        }

        return DunningBatchResult.builder()
                .executionDate(today)
                .overdueInvoicesCount(overdueCount)
                .reminderEmailsSentCount(reminderSentCount)
                .skippedDueToAntiSpamCount(skippedCount)
                .suspendedCustomersCount(suspendedCount)
                .details(details)
                .build();
    }

    private boolean isAutoSuspendEnabled() {
        if (systemSettingRepository == null) {
            return false;
        }
        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);
        return setting != null && Boolean.TRUE.equals(setting.getAutoSuspend());
    }

    private void recordAutoSuspendActivity(Customer customer, Invoice invoice, long daysOverdue) {
        try {
            User actor = invoice.getCreatedBy();
            if (actor == null) {
                actor = userRepository.findAll().stream().findFirst().orElse(null);
            }
            if (actor != null) {
                CustomerActivity activity = CustomerActivity.builder()
                        .customer(customer)
                        .user(actor)
                        .action("AUTO_SUSPENDED_OVERDUE")
                        .notes(String.format("Hệ thống tự động tạm khóa khách hàng do hóa đơn %s quá hạn %d ngày.",
                                invoice.getInvoiceNumber(), daysOverdue))
                        .build();
                customerActivityRepository.save(activity);
            }
            if (auditLogService != null) {
                auditLogService.logAction("Customer", customer.getId().toString(), "AUTO_SUSPEND",
                        CustomerStatus.ACTIVE.name(), CustomerStatus.SUSPENDED.name(), actor);
            }
        } catch (Exception e) {
            log.warn("Không thể ghi log Auto-Suspend cho khách hàng {}: {}", customer.getName(), e.getMessage());
        }
    }

    private String getMilestoneText(LocalDate dueDate, LocalDate today) {
        if (dueDate.minusDays(3).isEqual(today)) {
            return "Sắp đến hạn trong 3 ngày";
        }
        if (dueDate.isEqual(today)) {
            return "Đến hạn thanh toán hôm nay";
        }
        if (dueDate.plusDays(3).isEqual(today)) {
            return "Đã quá hạn 3 ngày";
        }
        if (dueDate.plusDays(7).isEqual(today)) {
            return "Cảnh báo nợ quá hạn 7 ngày";
        }
        return null;
    }

    private void recordCrmActivity(Invoice invoice, String milestoneText, BigDecimal remaining) {
        try {
            User user = invoice.getCreatedBy();
            if (user == null) {
                user = userRepository.findAll().stream().findFirst().orElse(null);
            }

            if (user != null && invoice.getCustomer() != null) {
                CustomerActivity activity = CustomerActivity.builder()
                        .customer(invoice.getCustomer())
                        .user(user)
                        .action("DUNNING_REMINDER")
                        .notes(String.format("Hệ thống tự động gửi email nhắc nợ hóa đơn %s (%s). Số tiền cần thu: %s VNĐ. Người nhận: %s",
                                invoice.getInvoiceNumber(), milestoneText, remaining.toPlainString(), invoice.getCustomer().getEmail()))
                        .build();
                customerActivityRepository.save(activity);
            }
        } catch (Exception e) {
            log.warn("Không thể ghi log CRM cho hóa đơn {}: {}", invoice.getInvoiceNumber(), e.getMessage());
        }
    }
}
