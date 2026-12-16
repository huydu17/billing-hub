package vn.java.b2bsystem.service;

import vn.java.b2bsystem.entity.Invoice;

public interface EmailService {
    void sendVerificationEmail(String firstName, String email, String verificationUrl);
    void sendPasswordResetEmail(String firstName, String email, String resetUrl);
    void sendTwoFactorCodeEmail(String firstName, String email, String code);
    void sendInvitationEmail(String firstName, String email, String roleName, String setPasswordUrl);
    void sendDebtReminderEmail(String customerName, String email, String totalDebt, String overdueAmount);
    void sendInvoiceReminderEmail(String customerName, String email, String invoiceNumber, String remainingAmount, String dueDate, String milestoneText);
    void sendInvoiceReminderEmailSync(String customerName, String email, String invoiceNumber, String remainingAmount, String dueDate, String milestoneText);
    void sendInvoiceIssuedEmail(Invoice invoice, byte[] pdfAttachment);
    void sendInvoiceIssuedEmailSync(Invoice invoice, byte[] pdfAttachment);
}
