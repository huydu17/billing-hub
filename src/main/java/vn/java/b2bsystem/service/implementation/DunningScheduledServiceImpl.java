package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.response.DunningBatchResult;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.PaymentRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.DunningScheduledService;
import vn.java.b2bsystem.service.EmailService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DunningScheduledServiceImpl implements DunningScheduledService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerActivityRepository customerActivityRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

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
        }

        return DunningBatchResult.builder()
                .executionDate(today)
                .overdueInvoicesCount(overdueCount)
                .reminderEmailsSentCount(reminderSentCount)
                .skippedDueToAntiSpamCount(skippedCount)
                .details(details)
                .build();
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
