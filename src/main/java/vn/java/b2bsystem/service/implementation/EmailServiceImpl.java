package vn.java.b2bsystem.service.implementation;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.service.EmailService;

import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final SystemSettingRepository systemSettingRepository;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${application.client.url:http://localhost:5173}")
    private String clientUrl;

    @Override
    @Async
    public void sendVerificationEmail(String firstName, String email, String verificationUrl) {
        String subject = "BillingHub - Kích hoạt tài khoản người dùng";
        String messageBody = String.format(
                "Xin chào %s,\n\n" +
                "Tài khoản của bạn trên hệ thống BillingHub đã được tạo thành công.\n" +
                "Vui lòng nhấn vào liên kết bên dưới để xác thực và kích hoạt tài khoản của bạn:\n%s\n\n" +
                "Liên kết này sẽ hết hạn sau 24 giờ.\n\n" +
                "Trân trọng,\nĐội ngũ Hỗ trợ Kỹ thuật BillingHub",
                firstName != null ? firstName : "Quý khách",
                verificationUrl
        );

        sendEmail(email, subject, messageBody, "XÁC THỰC TÀI KHOẢN");
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String firstName, String email, String resetUrl) {
        String subject = "BillingHub - Yêu cầu thiết lập lại mật khẩu";
        String messageBody = String.format(
                "Xin chào %s,\n\n" +
                "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản liên kết với email này.\n" +
                "Nếu bạn thực hiện yêu cầu này, vui lòng truy cập liên kết dưới đây để tạo mật khẩu mới:\n%s\n\n" +
                "Nếu bạn không thực hiện yêu cầu trên, vui lòng bỏ qua thư này hoặc thông báo ngay cho Quản trị viên hệ thống.\n\n" +
                "Trân trọng,\nĐội ngũ Bảo mật BillingHub",
                firstName != null ? firstName : "Quý khách",
                resetUrl
        );

        sendEmail(email, subject, messageBody, "ĐẶT LẠI MẬT KHẨU");
    }

    @Override
    @Async
    public void sendTwoFactorCodeEmail(String firstName, String email, String code) {
        String subject = "BillingHub - Mã xác thực 2 bước (OTP)";
        String messageBody = String.format(
                "Xin chào %s,\n\n" +
                "Mã xác thực bảo mật 2 bước (2FA OTP) của bạn là: %s\n\n" +
                "Mã này có hiệu lực trong vòng 5 phút. Vui lòng tuyệt đối không chia sẻ mã này cho bất kỳ ai.\n\n" +
                "Trân trọng,\nTrung tâm An toàn Thông tin BillingHub",
                firstName != null ? firstName : "Quý khách",
                code
        );

        sendEmail(email, subject, messageBody, "XÁC THỰC 2 BƯỚC (OTP)");
    }

    @Override
    @Async
    public void sendInvitationEmail(String firstName, String email, String roleName, String setPasswordUrl) {
        String subject = "BillingHub - Lời mời tham gia hệ thống và thiết lập mật khẩu";
        String messageBody = String.format(
                "Xin chào %s,\n\n" +
                "Bạn đã được Quản trị viên mời tham gia vào hệ thống Quản lý Cước & Hóa đơn B2B BillingHub với vai trò: [%s].\n\n" +
                "Để hoàn tất thủ tục onboarding và kích hoạt tài khoản, vui lòng nhấn vào đường dẫn dưới đây để thiết lập mật khẩu của bạn:\n" +
                "%s\n\n" +
                "Đường dẫn này có hiệu lực trong vòng 24 giờ kể từ thời điểm gửi thư.\n\n" +
                "Trân trọng,\nBan Quản trị Hệ thống BillingHub",
                firstName != null ? firstName : "Thành viên mới",
                roleName != null ? roleName : "Thành viên",
                setPasswordUrl
        );

        sendEmail(email, subject, messageBody, "THƯ MỜI & THIẾT LẬP MẬT KHẨU");
    }

    @Override
    @Async
    public void sendDebtReminderEmail(String customerName, String email, String totalDebt, String overdueAmount) {
        String subject = "BillingHub - Thông báo nhắc nợ cước phí dịch vụ";
        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);
        String bankInfo = (setting != null && setting.getBankInfo() != null)
                ? setting.getBankInfo()
                : "Số tài khoản 0123456789 - Ngân hàng TMCP Ngoại Thương Việt Nam (Vietcombank)";

        String messageBody = String.format(
                "Kính gửi Quý khách hàng %s,\n\n" +
                "Phòng Kế toán & Quản lý Cước xin thông báo về tình hình cước phí dịch vụ hiện tại của Quý khách:\n" +
                "- Tổng công nợ hiện tại: %s VNĐ\n" +
                "- Trong đó nợ đã quá hạn thanh toán: %s VNĐ\n\n" +
                "Kính đề nghị Quý khách kiểm tra đối soát và sắp xếp hoàn tất thanh toán để dịch vụ không bị gián đoạn.\n" +
                "Thông tin thụ hưởng: %s.\n\n" +
                "Nếu Quý khách đã thanh toán gần đây, xin vui lòng bỏ qua thư này.\n\n" +
                "Trân trọng cảm ơn sự hợp tác của Quý khách,\n" +
                "Phòng Quản lý Cước & Thu hồi Công nợ",
                customerName != null ? customerName : "Doanh nghiệp",
                totalDebt,
                overdueAmount,
                bankInfo
        );

        sendEmail(email, subject, messageBody, "NHẮC NỢ CÔNG NỢ");
    }

    @Override
    @Async
    public void sendInvoiceReminderEmail(String customerName, String email, String invoiceNumber, String remainingAmount, String dueDate, String milestoneText) {
        String subject = String.format("BillingHub - Thông báo thanh toán hóa đơn %s (%s)", invoiceNumber, milestoneText);
        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);
        String companyName = (setting != null && setting.getCompanyName() != null)
                ? setting.getCompanyName()
                : "CÔNG TY TNHH CÔNG NGHỆ BILLINGHUB VIỆT NAM";
        String bankAccount = (setting != null && setting.getBankAccount() != null)
                ? setting.getBankAccount()
                : "0123456789";
        String bankName = (setting != null && setting.getBankName() != null)
                ? setting.getBankName()
                : "Ngân hàng TMCP Ngoại Thương Việt Nam (Vietcombank)";

        String messageBody = String.format(
                "Kính gửi Quý khách hàng %s,\n\n" +
                "Hệ thống xin gửi thông báo thanh toán cho hóa đơn dịch vụ của Quý khách:\n" +
                "- Số hóa đơn: %s\n" +
                "- Tình trạng: %s\n" +
                "- Ngày đến hạn: %s\n" +
                "- Số tiền cần thanh toán: %s VNĐ\n\n" +
                "Thông tin thanh toán chuyển khoản:\n" +
                "- Tên tài khoản: %s\n" +
                "- Số tài khoản: %s\n" +
                "- Ngân hàng: %s\n" +
                "- Nội dung chuyển khoản: %s\n\n" +
                "Kính đề nghị Quý khách hoàn tất thanh toán đúng hạn để đảm bảo dịch vụ vận hành ổn định.\n" +
                "Nếu Quý khách đã thực hiện thanh toán trong vòng 24 giờ qua, xin vui lòng bỏ qua thông báo này.\n\n" +
                "Trân trọng cảm ơn sự hợp tác của Quý khách,\n" +
                "Phòng Kế toán & Quản lý Cước",
                customerName != null ? customerName : "Quý khách",
                invoiceNumber,
                milestoneText,
                dueDate,
                remainingAmount,
                companyName,
                bankAccount,
                bankName,
                invoiceNumber
        );

        sendEmail(email, subject, messageBody, "NHẮC NỢ HÓA ĐƠN " + invoiceNumber);
    }

    @Override
    @Async
    public void sendInvoiceIssuedEmail(Invoice invoice, byte[] pdfAttachment) {
        if (invoice == null || invoice.getCustomer() == null
                || invoice.getCustomer().getEmail() == null || invoice.getCustomer().getEmail().isBlank()) {
            log.warn("Không thể gửi email phát hành hóa đơn vì khách hàng chưa có email.");
            return;
        }

        String toEmail = invoice.getCustomer().getEmail();
        String invoiceNumber = invoice.getInvoiceNumber();
        String customerName = invoice.getCustomer().getName() != null ? invoice.getCustomer().getName() : "Quý khách";
        String totalFormatted = new DecimalFormat("#,###").format(invoice.getTotalAmount());
        String dueDateStr = invoice.getDueDate() != null
                ? invoice.getDueDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                : "-";

        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);
        String companyName = (setting != null && setting.getCompanyName() != null)
                ? setting.getCompanyName()
                : "CÔNG TY TNHH CÔNG NGHỆ BILLINGHUB VIỆT NAM";
        String bankAccount = (setting != null && setting.getBankAccount() != null)
                ? setting.getBankAccount()
                : "0123456789";
        String bankName = (setting != null && setting.getBankName() != null)
                ? setting.getBankName()
                : "Ngân hàng TMCP Ngoại thương Việt Nam (Vietcombank)";

        String subject = String.format("BillingHub - Thông báo phát hành hóa đơn %s (Kỳ %s)",
                invoiceNumber, invoice.getBillingPeriod());

        String invoiceDetailUrl = clientUrl + "/billing/invoices/" + invoice.getId();
        String htmlBody = String.format(
                "<div style='font-family: Arial, sans-serif; color: #262626; line-height: 1.6; max-width: 640px; margin: 0 auto;'>" +
                "<h2 style='color: #1890ff; border-bottom: 2px solid #1890ff; padding-bottom: 8px;'>THÔNG BÁO PHÁT HÀNH HÓA ĐƠN DỊCH VỤ</h2>" +
                "<p>Kính gửi <strong>%s</strong>,</p>" +
                "<p>Hệ thống BillingHub trân trọng thông báo hóa đơn cước phí dịch vụ của Quý khách đã được phát hành với thông tin chi tiết như sau:</p>" +
                "<table style='width: 100%%; border-collapse: collapse; margin: 16px 0;'>" +
                "<tr><td style='padding: 8px; border: 1px solid #e8e8e8; background: #fafafa;'><strong>Số hóa đơn</strong></td><td style='padding: 8px; border: 1px solid #e8e8e8; color: #1890ff;'><strong>%s</strong></td></tr>" +
                "<tr><td style='padding: 8px; border: 1px solid #e8e8e8; background: #fafafa;'><strong>Kỳ cước</strong></td><td style='padding: 8px; border: 1px solid #e8e8e8;'>%s</td></tr>" +
                "<tr><td style='padding: 8px; border: 1px solid #e8e8e8; background: #fafafa;'><strong>Tổng tiền thanh toán</strong></td><td style='padding: 8px; border: 1px solid #e8e8e8; color: #cf1322;'><strong>%s VNĐ</strong></td></tr>" +
                "<tr><td style='padding: 8px; border: 1px solid #e8e8e8; background: #fafafa;'><strong>Hạn thanh toán</strong></td><td style='padding: 8px; border: 1px solid #e8e8e8;'><strong>%s</strong></td></tr>" +
                "</table>" +
                "<div style='background: #f0f5ff; border: 1px solid #adc6ff; border-radius: 6px; padding: 12px; margin: 16px 0;'>" +
                "<strong>Thông tin thanh toán chuyển khoản:</strong><br/>" +
                "Đơn vị thụ hưởng: <strong>%s</strong><br/>" +
                "Số tài khoản: <strong>%s</strong> — %s<br/>" +
                "Nội dung chuyển khoản: <strong>TT %s</strong>" +
                "</div>" +
                "<p>Bản hóa đơn chi tiết định dạng PDF đã được đính kèm trong email này. Quý khách cũng có thể xem trực tuyến tại: <a href='%s'>%s</a></p>" +
                "<p style='color: #8c8c8c; font-size: 12px; margin-top: 24px;'>Trân trọng cảm ơn sự hợp tác của Quý khách,<br/>Phòng Kế toán &amp; Quản lý Cước — %s</p>" +
                "</div>",
                customerName, invoiceNumber, invoice.getBillingPeriod(), totalFormatted, dueDateStr,
                companyName, bankAccount, bankName, invoiceNumber, invoiceDetailUrl, invoiceDetailUrl, companyName
        );

        if (fromEmail == null || fromEmail.isBlank()) {
            log.info("[DEV MAIL SKIPPED - chưa cấu hình MAIL_USERNAME] Email phát hành hóa đơn {} (+ PDF {} bytes) tới {}",
                    invoiceNumber, pdfAttachment != null ? pdfAttachment.length : 0, toEmail);
            return;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            if (pdfAttachment != null && pdfAttachment.length > 0) {
                helper.addAttachment("Hoa_don_" + invoiceNumber + ".pdf", new ByteArrayResource(pdfAttachment), "application/pdf");
            }

            mailSender.send(mimeMessage);
            log.info("Email [PHÁT HÀNH HÓA ĐƠN {} + PDF] đã được gửi thành công tới: {}", invoiceNumber, toEmail);
        } catch (Exception exception) {
            log.error("Không thể gửi email phát hành hóa đơn {} tới {}: {}", invoiceNumber, toEmail, exception.getMessage());
        }
    }

    private void sendEmail(String toEmail, String subject, String body, String type) {
        if (fromEmail == null || fromEmail.isBlank()) {
            log.info("[DEV MAIL SKIPPED - chưa cấu hình MAIL_USERNAME] Email [{}] tới {}: {}", type, toEmail, subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email [{}] đã được gửi thành công tới: {}", type, toEmail);
        } catch (Exception exception) {
            log.error("Không thể gửi email [{}] tới {}: {}", type, toEmail, exception.getMessage());
        }
    }
}
