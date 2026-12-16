package vn.java.b2bsystem.service.implementation;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.service.EmailService;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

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

    private static final String THEME_BLUE = "#1677ff";
    private static final String THEME_ORANGE = "#d46b08";
    private static final String THEME_RED = "#cf1322";
    private static final String THEME_GREEN = "#389e0d";

    @Override
    @Async
    public void sendVerificationEmail(String firstName, String email, String verificationUrl) {
        String subject = "BillingHub — Kích hoạt tài khoản người dùng";
        String name = escapeHtml(firstName != null && !firstName.isBlank() ? firstName : "Quý khách");

        String content = ""
                + "<p style='margin:0 0 14px;'>Xin chào <strong>" + name + "</strong>,</p>"
                + "<p style='margin:0 0 18px;color:#434343;'>Tài khoản của bạn trên hệ thống <strong>BillingHub</strong> đã được khởi tạo. Vui lòng nhấn vào nút bên dưới để xác thực email và kích hoạt tài khoản:</p>"
                + buildCtaButton("Kích hoạt tài khoản ngay", verificationUrl, THEME_BLUE)
                + buildNoticeBox("#f0f5ff", "#adc6ff", "#1d39c4",
                    "Liên kết xác thực này có hiệu lực trong vòng <strong>24 giờ</strong> kể từ thời điểm gửi thư.")
                + buildFallbackLink(verificationUrl);

        String html = buildEmailLayout("Kích hoạt tài khoản", THEME_BLUE, content);
        sendHtmlEmail(email, subject, html, "XÁC THỰC TÀI KHOẢN", null, null);
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String firstName, String email, String resetUrl) {
        String subject = "BillingHub — Yêu cầu đặt lại mật khẩu";
        String name = escapeHtml(firstName != null && !firstName.isBlank() ? firstName : "Quý khách");

        String content = ""
                + "<p style='margin:0 0 14px;'>Xin chào <strong>" + name + "</strong>,</p>"
                + "<p style='margin:0 0 18px;color:#434343;'>Chúng tôi vừa nhận được yêu cầu đặt lại mật khẩu cho tài khoản gắn với địa chỉ email này. Nhấn vào nút bên dưới để tạo mật khẩu mới:</p>"
                + buildCtaButton("Đặt lại mật khẩu mới", resetUrl, THEME_BLUE)
                + buildNoticeBox("#fff7e6", "#ffd591", "#ad4e00",
                    "<strong>Lưu ý bảo mật:</strong> Nếu bạn không gửi yêu cầu này, hãy bỏ qua thư này — mật khẩu hiện tại của bạn vẫn hoàn toàn an toàn.")
                + buildFallbackLink(resetUrl);

        String html = buildEmailLayout("Đặt lại mật khẩu", THEME_BLUE, content);
        sendHtmlEmail(email, subject, html, "ĐẶT LẠI MẬT KHẨU", null, null);
    }

    @Override
    @Async
    public void sendTwoFactorCodeEmail(String firstName, String email, String code) {
        String subject = "BillingHub — Mã xác thực đăng nhập 2 bước";
        String name = escapeHtml(firstName != null && !firstName.isBlank() ? firstName : "Quý khách");
        String safeCode = escapeHtml(code != null ? code : "");

        String content = ""
                + "<p style='margin:0 0 14px;'>Xin chào <strong>" + name + "</strong>,</p>"
                + "<p style='margin:0 0 18px;color:#434343;'>Vui lòng nhập mã xác thực bảo mật 2 bước dưới đây để hoàn tất đăng nhập vào hệ thống:</p>"
                + "<div style='text-align:center;margin:24px 0;'>"
                + "  <div style='display:inline-block;background:#f0f5ff;border:2px dashed #69b1ff;border-radius:10px;padding:16px 36px;'>"
                + "    <div style='font-size:11px;text-transform:uppercase;letter-spacing:1.5px;color:#595959;margin-bottom:6px;'>Mã xác thực của bạn</div>"
                + "    <div style='font-size:34px;font-weight:800;letter-spacing:10px;color:#0958d9;font-family:\"Courier New\",monospace;'>" + safeCode + "</div>"
                + "  </div>"
                + "</div>"
                + buildNoticeBox("#fff1f0", "#ffa39e", "#a8071a",
                    "Mã xác thực có hiệu lực trong vòng <strong>5 phút</strong>. Tuyệt đối không chia sẻ mã này với bất kỳ ai, kể cả nhân viên hỗ trợ.");

        String html = buildEmailLayout("Xác thực đăng nhập 2 bước", THEME_BLUE, content);
        sendHtmlEmail(email, subject, html, "XÁC THỰC 2 BƯỚC", null, null);
    }

    @Override
    @Async
    public void sendInvitationEmail(String firstName, String email, String roleName, String setPasswordUrl) {
        String subject = "BillingHub — Thư mời tham gia hệ thống & thiết lập mật khẩu";
        String name = escapeHtml(firstName != null && !firstName.isBlank() ? firstName : "Thành viên mới");
        String roleVi = escapeHtml(translateRole(roleName));

        String content = ""
                + "<p style='margin:0 0 14px;'>Xin chào <strong>" + name + "</strong>,</p>"
                + "<p style='margin:0 0 16px;color:#434343;'>Quản trị viên đã tạo tài khoản và mời bạn tham gia hệ thống quản lý cước &amp; hóa đơn <strong>BillingHub</strong>.</p>"
                + "<table role='presentation' style='width:100%;border-collapse:collapse;margin:16px 0;font-size:14px;'>"
                + buildInfoRow("Email đăng nhập", escapeHtml(email), "#262626", true)
                + buildInfoRow("Vai trò được cấp", roleVi, THEME_BLUE, true)
                + "</table>"
                + "<p style='margin:16px 0 8px;color:#434343;'>Nhấn vào nút bên dưới để thiết lập mật khẩu đăng nhập lần đầu và bắt đầu sử dụng hệ thống:</p>"
                + buildCtaButton("Thiết lập mật khẩu & kích hoạt", setPasswordUrl, THEME_GREEN)
                + buildNoticeBox("#f6ffed", "#b7eb8f", "#237804",
                    "Liên kết thiết lập mật khẩu có hiệu lực trong vòng <strong>24 giờ</strong> kể từ thời điểm gửi thư.")
                + buildFallbackLink(setPasswordUrl);

        String html = buildEmailLayout("Chào mừng thành viên mới", THEME_BLUE, content);
        sendHtmlEmail(email, subject, html, "THƯ MỜI & THIẾT LẬP MẬT KHẨU", null, null);
    }

    @Override
    @Async
    public void sendDebtReminderEmail(String customerName, String email, String totalDebt, String overdueAmount) {
        String subject = "BillingHub — Thông báo nhắc thanh toán công nợ dịch vụ";
        String name = escapeHtml(customerName != null && !customerName.isBlank() ? customerName : "Quý khách hàng");
        SystemSetting setting = getSystemSetting();

        String content = ""
                + "<p style='margin:0 0 14px;'>Kính gửi <strong>" + name + "</strong>,</p>"
                + "<p style='margin:0 0 16px;color:#434343;'>Phòng Kế toán &amp; Quản lý Cước xin gửi thông báo tổng hợp tình hình công nợ dịch vụ hiện tại của Quý khách:</p>"
                + "<table role='presentation' style='width:100%;border-collapse:collapse;margin:16px 0;font-size:14px;'>"
                + buildInfoRow("Tổng công nợ hiện tại", formatAmountString(totalDebt) + " VNĐ", "#262626", true)
                + buildInfoRow("Trong đó nợ đã quá hạn", formatAmountString(overdueAmount) + " VNĐ", THEME_RED, true)
                + "</table>"
                + "<p style='margin:14px 0;color:#434343;'>Kính đề nghị Quý khách kiểm tra đối soát và sắp xếp thanh toán sớm để dịch vụ không bị gián đoạn.</p>"
                + buildBankTransferBox(setting, null)
                + buildNoticeBox("#fafafa", "#d9d9d9", "#595959",
                    "Nếu Quý khách đã thực hiện thanh toán gần đây, xin vui lòng bỏ qua thông báo này.");

        String html = buildEmailLayout("Thông báo nhắc công nợ", THEME_ORANGE, content);
        sendHtmlEmail(email, subject, html, "NHẮC NỢ CÔNG NỢ", null, null);
    }

    @Override
    @Async
    public void sendInvoiceReminderEmail(String customerName, String email, String invoiceNumber,
                                         String remainingAmount, String dueDate, String milestoneText) {
        doSendInvoiceReminderEmail(customerName, email, invoiceNumber, remainingAmount, dueDate, milestoneText, false);
    }

    @Override
    public void sendInvoiceReminderEmailSync(String customerName, String email, String invoiceNumber,
                                             String remainingAmount, String dueDate, String milestoneText) {
        doSendInvoiceReminderEmail(customerName, email, invoiceNumber, remainingAmount, dueDate, milestoneText, true);
    }

    private void doSendInvoiceReminderEmail(String customerName, String email, String invoiceNumber,
                                            String remainingAmount, String dueDate, String milestoneText,
                                            boolean rethrowOnFailure) {
        String safeInv = escapeHtml(invoiceNumber != null ? invoiceNumber : "");
        String safeMilestone = escapeHtml(milestoneText != null ? milestoneText : "Cần thanh toán");
        String subject = String.format("BillingHub — Thông báo thanh toán hóa đơn %s (%s)", invoiceNumber, milestoneText);
        String name = escapeHtml(customerName != null && !customerName.isBlank() ? customerName : "Quý khách hàng");
        SystemSetting setting = getSystemSetting();

        boolean isOverdue = milestoneText != null && milestoneText.toLowerCase().contains("quá hạn");
        String headerColor = isOverdue ? THEME_RED : THEME_ORANGE;

        String content = ""
                + "<p style='margin:0 0 14px;'>Kính gửi <strong>" + name + "</strong>,</p>"
                + "<p style='margin:0 0 16px;color:#434343;'>Hệ thống xin gửi thông báo nhắc thanh toán cho hóa đơn dịch vụ của Quý khách với thông tin chi tiết sau:</p>"
                + "<table role='presentation' style='width:100%;border-collapse:collapse;margin:16px 0;font-size:14px;'>"
                + buildInfoRow("Số hóa đơn", safeInv, THEME_BLUE, true)
                + buildInfoRow("Tình trạng", safeMilestone, headerColor, true)
                + buildInfoRow("Hạn thanh toán", formatDueDateString(dueDate), "#262626", true)
                + buildInfoRow("Số tiền cần thanh toán", formatAmountString(remainingAmount) + " VNĐ", THEME_RED, true)
                + "</table>"
                + buildBankTransferBox(setting, invoiceNumber)
                + buildNoticeBox("#fafafa", "#d9d9d9", "#595959",
                    "Nếu Quý khách đã hoàn tất chuyển khoản trong vòng 24 giờ qua, xin vui lòng bỏ qua thư này.");

        String html = buildEmailLayout("Nhắc thanh toán hóa đơn", headerColor, content);
        sendHtmlEmail(email, subject, html, "NHẮC NỢ HÓA ĐƠN " + invoiceNumber, null, null, rethrowOnFailure);
    }

    @Override
    @Async
    public void sendInvoiceIssuedEmail(Invoice invoice, byte[] pdfAttachment) {
        doSendInvoiceIssuedEmail(invoice, pdfAttachment, false);
    }

    @Override
    public void sendInvoiceIssuedEmailSync(Invoice invoice, byte[] pdfAttachment) {
        doSendInvoiceIssuedEmail(invoice, pdfAttachment, true);
    }

    private void doSendInvoiceIssuedEmail(Invoice invoice, byte[] pdfAttachment, boolean rethrowOnFailure) {
        if (invoice == null || invoice.getCustomer() == null
                || invoice.getCustomer().getEmail() == null || invoice.getCustomer().getEmail().isBlank()) {
            log.warn("Không thể gửi email phát hành hóa đơn vì khách hàng chưa có email.");
            return;
        }

        String toEmail = invoice.getCustomer().getEmail();
        String invoiceNumber = invoice.getInvoiceNumber();
        String customerName = escapeHtml(invoice.getCustomer().getName() != null ? invoice.getCustomer().getName() : "Quý khách hàng");
        String totalFormatted = formatBigDecimal(invoice.getTotalAmount());
        String dueDateStr = invoice.getDueDate() != null
                ? invoice.getDueDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                : "-";
        String billingPeriod = escapeHtml(invoice.getBillingPeriod() != null ? invoice.getBillingPeriod() : "-");

        SystemSetting setting = getSystemSetting();
        String subject = String.format("BillingHub — Thông báo phát hành hóa đơn %s (Kỳ %s)",
                invoiceNumber, invoice.getBillingPeriod());
        String invoiceDetailUrl = clientUrl + "/billing/invoices/" + invoice.getId();

        String content = ""
                + "<p style='margin:0 0 14px;'>Kính gửi <strong>" + customerName + "</strong>,</p>"
                + "<p style='margin:0 0 16px;color:#434343;'>Hóa đơn cước phí dịch vụ của Quý khách đã được phát hành chính thức. Chi tiết hóa đơn như sau:</p>"
                + "<table role='presentation' style='width:100%;border-collapse:collapse;margin:16px 0;font-size:14px;'>"
                + buildInfoRow("Số hóa đơn", escapeHtml(invoiceNumber), THEME_BLUE, true)
                + buildInfoRow("Kỳ cước", billingPeriod, "#262626", false)
                + buildInfoRow("Hạn thanh toán", dueDateStr, "#262626", true)
                + buildInfoRow("Tổng tiền thanh toán", totalFormatted + " VNĐ", THEME_RED, true)
                + "</table>"
                + buildBankTransferBox(setting, invoiceNumber)
                + buildCtaButton("Xem hóa đơn trực tuyến", invoiceDetailUrl, THEME_BLUE)
                + buildNoticeBox("#f0f5ff", "#adc6ff", "#1d39c4",
                    "Bản hóa đơn chi tiết định dạng <strong>PDF</strong> đã được đính kèm trực tiếp trong email này để Quý khách tiện lưu trữ và đối soát.");

        String html = buildEmailLayout("Thông báo phát hành hóa đơn", THEME_BLUE, content);
        String attachmentName = (pdfAttachment != null && pdfAttachment.length > 0)
                ? "Hoa_don_" + invoiceNumber + ".pdf"
                : null;
        sendHtmlEmail(toEmail, subject, html, "PHÁT HÀNH HÓA ĐƠN " + invoiceNumber, pdfAttachment, attachmentName, rethrowOnFailure);
    }

    // ── Shared HTML Email Template Builders ──────────────────────────────────

    private String buildEmailLayout(String badgeTitle, String accentColor, String innerContent) {
        SystemSetting setting = getSystemSetting();
        String companyName = escapeHtml(setting != null && setting.getCompanyName() != null && !setting.getCompanyName().isBlank()
                ? setting.getCompanyName()
                : "Công ty TNHH Công nghệ BillingHub Việt Nam");
        String address = escapeHtml(setting != null && setting.getAddress() != null && !setting.getAddress().isBlank()
                ? setting.getAddress()
                : "");
        String phone = escapeHtml(setting != null && setting.getPhone() != null && !setting.getPhone().isBlank()
                ? setting.getPhone()
                : "1800 1260");
        String supportEmail = escapeHtml(setting != null && setting.getEmail() != null && !setting.getEmail().isBlank()
                ? setting.getEmail()
                : "");

        StringBuilder footerMeta = new StringBuilder();
        footerMeta.append("<div style='font-weight:600;color:#434343;margin-bottom:4px;'>").append(companyName).append("</div>");
        if (!address.isEmpty()) {
            footerMeta.append("<div>").append(address).append("</div>");
        }
        footerMeta.append("<div>Hotline hỗ trợ: <strong>").append(phone).append("</strong>");
        if (!supportEmail.isEmpty()) {
            footerMeta.append(" &nbsp;|&nbsp; Email: ").append(supportEmail);
        }
        footerMeta.append("</div>");

        return "<!DOCTYPE html>"
                + "<html lang='vi'><head><meta charset='UTF-8'/><meta name='viewport' content='width=device-width,initial-scale=1.0'/></head>"
                + "<body style='margin:0;padding:0;background-color:#f4f6f9;font-family:\"Segoe UI\",Roboto,Helvetica,Arial,sans-serif;color:#262626;line-height:1.6;'>"
                + "<table role='presentation' width='100%' cellpadding='0' cellspacing='0' style='background-color:#f4f6f9;padding:28px 12px;'>"
                + "  <tr><td align='center'>"
                + "    <table role='presentation' width='600' cellpadding='0' cellspacing='0' style='max-width:600px;width:100%;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e6ebf1;'>"
                + "      <tr>"
                + "        <td style='background:" + accentColor + ";padding:24px 32px;'>"
                + "          <div style='font-size:20px;font-weight:800;letter-spacing:1px;color:#ffffff;margin-bottom:4px;'>BILLING HUB</div>"
                + "          <div style='font-size:14px;color:rgba(255,255,255,0.92);font-weight:500;'>" + escapeHtml(badgeTitle) + "</div>"
                + "        </td>"
                + "      </tr>"
                + "      <tr>"
                + "        <td style='padding:28px 32px;font-size:14px;color:#262626;'>"
                +            innerContent
                + "        </td>"
                + "      </tr>"
                + "      <tr>"
                + "        <td style='background:#fafafa;border-top:1px solid #f0f0f0;padding:18px 32px;font-size:12px;color:#8c8c8c;line-height:1.6;'>"
                +            footerMeta
                + "          <div style='margin-top:8px;font-size:11px;color:#bfbfbf;'>Đây là email tự động từ hệ thống BillingHub, vui lòng không trả lời trực tiếp thư này.</div>"
                + "        </td>"
                + "      </tr>"
                + "    </table>"
                + "  </td></tr>"
                + "</table>"
                + "</body></html>";
    }

    private String buildCtaButton(String label, String url, String bgColor) {
        String safeUrl = escapeHtml(url != null ? url : "#");
        return "<div style='text-align:center;margin:24px 0;'>"
                + "  <a href='" + safeUrl + "' target='_blank' "
                + "     style='display:inline-block;background-color:" + bgColor + ";color:#ffffff;text-decoration:none;"
                + "            font-weight:600;font-size:15px;padding:12px 28px;border-radius:8px;'>"
                +      escapeHtml(label)
                + "  </a>"
                + "</div>";
    }

    private String buildFallbackLink(String url) {
        String safeUrl = escapeHtml(url != null ? url : "");
        return "<div style='margin-top:18px;padding-top:14px;border-top:1px dashed #e8e8e8;font-size:12px;color:#8c8c8c;'>"
                + "Nếu nút bấm không hoạt động, bạn có thể sao chép đường dẫn sau vào trình duyệt:<br/>"
                + "<a href='" + safeUrl + "' style='color:#1677ff;word-break:break-all;'>" + safeUrl + "</a>"
                + "</div>";
    }

    private String buildNoticeBox(String bg, String border, String textColor, String htmlText) {
        return "<div style='background:" + bg + ";border:1px solid " + border + ";border-radius:8px;padding:12px 14px;margin:16px 0;font-size:13px;color:" + textColor + ";'>"
                + htmlText
                + "</div>";
    }

    private String buildInfoRow(String label, String value, String valueColor, boolean boldValue) {
        String weight = boldValue ? "font-weight:600;" : "";
        return "<tr>"
                + "<td style='padding:10px 12px;border:1px solid #f0f0f0;background:#fafafa;color:#595959;width:42%;'>" + escapeHtml(label) + "</td>"
                + "<td style='padding:10px 12px;border:1px solid #f0f0f0;color:" + valueColor + ";" + weight + "'>" + value + "</td>"
                + "</tr>";
    }

    private String buildBankTransferBox(SystemSetting setting, String invoiceNumber) {
        String companyName = escapeHtml(setting != null && setting.getCompanyName() != null && !setting.getCompanyName().isBlank()
                ? setting.getCompanyName()
                : "Công ty TNHH Công nghệ BillingHub Việt Nam");
        String bankInfo = setting != null && setting.getBankInfo() != null && !setting.getBankInfo().isBlank()
                ? escapeHtml(setting.getBankInfo())
                : null;
        String bankAccount = escapeHtml(setting != null && setting.getBankAccount() != null && !setting.getBankAccount().isBlank()
                ? setting.getBankAccount()
                : "0123456789");
        String bankName = escapeHtml(setting != null && setting.getBankName() != null && !setting.getBankName().isBlank()
                ? setting.getBankName()
                : "Ngân hàng TMCP Ngoại thương Việt Nam (Vietcombank)");

        StringBuilder sb = new StringBuilder();
        sb.append("<div style='background:#f6f9ff;border:1px solid #d6e4ff;border-radius:8px;padding:14px 16px;margin:18px 0;font-size:13px;color:#262626;'>");
        sb.append("<div style='font-weight:700;color:#1d39c4;margin-bottom:8px;'>Thông tin thanh toán chuyển khoản</div>");
        if (bankInfo != null) {
            sb.append("<div>").append(bankInfo).append("</div>");
        } else {
            sb.append("<div>Đơn vị thụ hưởng: <strong>").append(companyName).append("</strong></div>");
            sb.append("<div>Số tài khoản: <strong>").append(bankAccount).append("</strong> — ").append(bankName).append("</div>");
        }
        if (invoiceNumber != null && !invoiceNumber.isBlank()) {
            sb.append("<div style='margin-top:4px;'>Nội dung chuyển khoản: <strong style='color:#cf1322;'>TT ").append(escapeHtml(invoiceNumber)).append("</strong></div>");
        }
        sb.append("</div>");
        return sb.toString();
    }

    private void sendHtmlEmail(String toEmail, String subject, String htmlBody, String type,
                               byte[] attachmentBytes, String attachmentFilename) {
        sendHtmlEmail(toEmail, subject, htmlBody, type, attachmentBytes, attachmentFilename, false);
    }

    private void sendHtmlEmail(String toEmail, String subject, String htmlBody, String type,
                               byte[] attachmentBytes, String attachmentFilename, boolean rethrowOnFailure) {
        if (fromEmail == null || fromEmail.isBlank()) {
            log.info("[DEV MAIL SKIPPED - chưa cấu hình MAIL_USERNAME] Email [{}] tới {}: {}", type, toEmail, subject);
            return;
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            if (attachmentBytes != null && attachmentBytes.length > 0 && attachmentFilename != null) {
                helper.addAttachment(attachmentFilename, new ByteArrayResource(attachmentBytes), "application/pdf");
            }

            mailSender.send(mimeMessage);
            log.info("Email [{}] đã được gửi thành công tới: {}", type, toEmail);
        } catch (Exception exception) {
            log.error("Không thể gửi email [{}] tới {}: {}", type, toEmail, exception.getMessage());
            if (rethrowOnFailure) {
                throw new IllegalStateException("Gửi email [" + type + "] tới " + toEmail + " thất bại: " + exception.getMessage(), exception);
            }
        }
    }

    private SystemSetting getSystemSetting() {
        return systemSettingRepository != null
                ? systemSettingRepository.findFirstByOrderByIdAsc().orElse(null)
                : null;
    }

    private String translateRole(String roleName) {
        if (roleName == null) return "Thành viên";
        return switch (roleName.trim().toUpperCase()) {
            case "ADMIN" -> "Quản trị viên";
            case "SYSADMIN" -> "Quản trị hệ thống";
            case "MANAGER" -> "Quản lý";
            case "SALE" -> "Kinh doanh";
            case "ACCOUNTANT" -> "Kế toán";
            default -> roleName;
        };
    }

    private String formatBigDecimal(BigDecimal value) {
        BigDecimal safe = value != null ? value : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0", symbols).format(safe);
    }

    private String formatAmountString(String raw) {
        if (raw == null || raw.isBlank()) return "0";
        try {
            String normalized = raw.replace(",", "").trim();
            return formatBigDecimal(new BigDecimal(normalized));
        } catch (NumberFormatException ex) {
            return escapeHtml(raw);
        }
    }

    private String formatDueDateString(String raw) {
        if (raw == null || raw.isBlank()) return "-";
        try {
            return LocalDate.parse(raw.trim()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception ex) {
            return escapeHtml(raw);
        }
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
