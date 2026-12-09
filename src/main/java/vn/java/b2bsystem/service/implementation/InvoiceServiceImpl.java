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
import vn.java.b2bsystem.dto.response.CustomerDebtResponse;
import vn.java.b2bsystem.dto.response.InvoiceResponse;
import vn.java.b2bsystem.dtomapper.InvoiceDTOMapper;
import vn.java.b2bsystem.entity.*;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.PaymentStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.*;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.InvoicePdfService;
import vn.java.b2bsystem.service.InvoiceService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final CustomerRepository customerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final ServiceRepository serviceRepository;
    private final PaymentRepository paymentRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final EmailService emailService;
    private final InvoicePdfService invoicePdfService;
    private final AuditLogService auditLogService;

    @Override
    public InvoiceResponse createInvoice(InvoiceCreateRequest form, User authenticatedUser) {
        Customer customer = customerRepository.findById(form.getCustomerId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ApiException("Không tìm thấy khách hàng với mã ID: " + form.getCustomerId()));

        if (customer.getStatus() == CustomerStatus.SUSPENDED) {
            throw new ApiException("Khách hàng '" + customer.getName() + "' đang bị tạm ngưng do nợ quá hạn. Vui lòng thu hồi công nợ cũ trước khi lập hóa đơn mới.");
        }
        if (customer.getStatus() == CustomerStatus.CHURNED) {
            throw new ApiException("Khách hàng '" + customer.getName() + "' đã ngừng sử dụng dịch vụ. Vui lòng kích hoạt lại hoặc đăng ký thuê bao mới trước khi lập hóa đơn.");
        }

        Subscription subscription = null;
        if (form.getSubscriptionId() != null) {
            subscription = subscriptionRepository.findById(form.getSubscriptionId()).orElse(null);
        }

        // 1. Tính toán giá trị các món hàng
        BigDecimal subtotal = BigDecimal.ZERO;
        List<InvoiceItem> itemsToSave = new ArrayList<>();
        Set<Long> seenServiceIds = new HashSet<>();

        BigDecimal defaultTaxRate = form.getTaxRate() != null ? form.getTaxRate() : BigDecimal.valueOf(10);

        for (InvoiceItemRequest itemReq : form.getItems()) {
            vn.java.b2bsystem.entity.Service service = null;
            if (itemReq.getServiceId() != null) {
                service = serviceRepository.findById(itemReq.getServiceId())
                        .orElseThrow(() -> new ApiException("Không tìm thấy dịch vụ với mã ID: " + itemReq.getServiceId()));
                if (!service.isActive()) {
                    throw new ApiException("Dịch vụ '" + service.getName() + "' hiện đang ngừng kinh doanh, không thể lập hóa đơn mới.");
                }
                if (!seenServiceIds.add(service.getId())) {
                    throw new ApiException("Dịch vụ '" + service.getName() + "' bị chọn trùng lặp trên cùng một hóa đơn. Vui lòng gộp vào cột Số lượng.");
                }
            }

            BigDecimal itemAmount = itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            BigDecimal itemTaxRate = (service != null && service.getTaxRate() != null)
                    ? service.getTaxRate()
                    : (itemReq.getTaxRate() != null ? itemReq.getTaxRate() : defaultTaxRate);

            subtotal = subtotal.add(itemAmount);

            InvoiceItem item = InvoiceItem.builder()
                    .service(service)
                    .description(itemReq.getDescription())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .amount(itemAmount)
                    .taxRate(itemTaxRate)
                    .build();
            itemsToSave.add(item);
        }

        // 2. Validate & phân bổ chiết khấu thương mại, tính thuế VAT chuẩn kế toán trên từng dòng dịch vụ
        BigDecimal discount = form.getDiscount() != null ? form.getDiscount() : BigDecimal.ZERO;
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException("Chiết khấu không được nhỏ hơn 0.");
        }
        if (discount.compareTo(subtotal) > 0) {
            throw new ApiException("Chiết khấu không được vượt quá tổng tiền hàng.");
        }

        BigDecimal taxableAmount = subtotal.subtract(discount).max(BigDecimal.ZERO);
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        for (InvoiceItem item : itemsToSave) {
            BigDecimal lineTaxable = item.getAmount();
            if (discount.compareTo(BigDecimal.ZERO) > 0 && subtotal.compareTo(BigDecimal.ZERO) > 0) {
                lineTaxable = item.getAmount()
                        .multiply(taxableAmount)
                        .divide(subtotal, 6, RoundingMode.HALF_UP);
            }
            BigDecimal itemTaxAmount = lineTaxable
                    .multiply(item.getTaxRate())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            item.setTaxAmount(itemTaxAmount);
            totalTaxAmount = totalTaxAmount.add(itemTaxAmount);
        }

        BigDecimal taxRate = (taxableAmount.compareTo(BigDecimal.ZERO) > 0)
                ? totalTaxAmount.multiply(BigDecimal.valueOf(100)).divide(taxableAmount, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal taxAmount = totalTaxAmount;
        BigDecimal totalAmount = taxableAmount.add(taxAmount);

        // 3. Ngày tháng & Trạng thái
        LocalDate issueDate = form.getIssueDate() != null ? form.getIssueDate() : LocalDate.now();
        LocalDate dueDate = form.getDueDate() != null ? form.getDueDate() : issueDate.plusDays(15);
        InvoiceStatus status = form.getStatus() != null ? form.getStatus() : InvoiceStatus.DRAFT;
        String billingPeriod = form.getBillingPeriod() != null ? form.getBillingPeriod() :
                issueDate.format(DateTimeFormatter.ofPattern("MM/yyyy"));

        String invoiceNumber = generateUniqueInvoiceNumber();

        // 4. Lưu Invoice
        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumber)
                .customer(customer)
                .subscription(subscription)
                .subtotal(subtotal)
                .discount(discount)
                .taxRate(taxRate)
                .taxAmount(taxAmount)
                .totalAmount(totalAmount)
                .status(status)
                .billingPeriod(billingPeriod)
                .issueDate(issueDate)
                .dueDate(dueDate)
                .notes(form.getNotes())
                .createdBy(authenticatedUser)
                .build();

        Invoice savedInvoice = invoiceRepository.save(invoice);

        // 5. Gắn Invoice vào Items và lưu
        for (InvoiceItem item : itemsToSave) {
            item.setInvoice(savedInvoice);
            invoiceItemRepository.save(item);
        }
        savedInvoice.setItems(itemsToSave);

        log.info("Hóa đơn {} đã được tạo cho khách hàng: {}", invoiceNumber, customer.getName());
        auditLogService.logAction("Invoice", savedInvoice.getId().toString(), "CREATE", null, invoiceNumber + " (Tổng: " + totalAmount + ")", authenticatedUser);
        return InvoiceDTOMapper.fromInvoice(savedInvoice);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceResponse> getInvoices(int page, int size, InvoiceStatus status, String search) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        String searchParam = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        return invoiceRepository.searchInvoices(status, searchParam, pageRequest)
                .map(InvoiceDTOMapper::fromInvoice);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy hóa đơn với mã ID: " + id));
        return InvoiceDTOMapper.fromInvoice(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByNumber(String invoiceNumber) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ApiException("Không tìm thấy hóa đơn với số: " + invoiceNumber));
        return InvoiceDTOMapper.fromInvoice(invoice);
    }

    @Override
    public InvoiceResponse issueInvoice(Long id, User authenticatedUser) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy hóa đơn với mã ID: " + id));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new ApiException("Hóa đơn này đã được thanh toán, không thể phát hành lại.");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new ApiException("Hóa đơn này đã bị hủy, không thể phát hành.");
        }
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ApiException("Hóa đơn này đã được phát hành trước đó (trạng thái hiện tại: " + invoice.getStatus() + ").");
        }
        if (invoice.getCustomer() != null && invoice.getCustomer().isDeleted()) {
            throw new ApiException("Không thể phát hành hóa đơn cho khách hàng đã bị xóa.");
        }

        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setIssueDate(LocalDate.now());
        if (invoice.getDueDate() == null || invoice.getDueDate().isBefore(invoice.getIssueDate())) {
            invoice.setDueDate(invoice.getIssueDate().plusDays(15));
        }

        Invoice updated = invoiceRepository.save(invoice);
        log.info("Hóa đơn {} đã được phát hành chính thức bởi {}", updated.getInvoiceNumber(), authenticatedUser.getEmail());
        auditLogService.logAction("Invoice", updated.getId().toString(), "ISSUE", InvoiceStatus.DRAFT.name(), InvoiceStatus.ISSUED.name(), authenticatedUser);

        // Tự động render PDF & gửi email báo cước khi phát hành hóa đơn (nếu bật autoSendEmail)
        sendIssuedInvoiceNotification(updated);

        return InvoiceDTOMapper.fromInvoice(updated);
    }

    private void sendIssuedInvoiceNotification(Invoice invoice) {
        if (invoice.getCustomer() == null || invoice.getCustomer().getEmail() == null
                || invoice.getCustomer().getEmail().isBlank()) {
            return;
        }
        if (emailService == null || invoicePdfService == null) {
            return;
        }
        boolean autoSendEmail = true;
        if (systemSettingRepository != null) {
            SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);
            if (setting != null && Boolean.FALSE.equals(setting.getAutoSendEmail())) {
                autoSendEmail = false;
            }
        }
        if (!autoSendEmail) {
            log.info("Tự động gửi email đang tắt trong SystemSetting — bỏ qua gửi email hóa đơn {}", invoice.getInvoiceNumber());
            return;
        }
        try {
            byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoice);
            emailService.sendInvoiceIssuedEmail(invoice, pdfBytes);
        } catch (Exception ex) {
            log.warn("Phát hành hóa đơn {} thành công nhưng gửi email kèm PDF thất bại: {}",
                    invoice.getInvoiceNumber(), ex.getMessage());
        }
    }

    @Override
    public InvoiceResponse cancelInvoice(Long id, User authenticatedUser) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy hóa đơn với mã ID: " + id));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new ApiException("Không thể hủy hóa đơn đã thanh toán hoàn tất.");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new ApiException("Hóa đơn này đã được hủy trước đó.");
        }
        if (paymentRepository != null) {
            BigDecimal alreadyPaid = paymentRepository.sumAmountByInvoiceIdAndStatus(id, PaymentStatus.CONFIRMED);
            if (alreadyPaid != null && alreadyPaid.compareTo(BigDecimal.ZERO) > 0) {
                throw new ApiException("Không thể hủy hóa đơn đã ghi nhận thanh toán một phần (" + alreadyPaid.toPlainString() + " VNĐ).");
            }
        }

        InvoiceStatus oldStatus = invoice.getStatus();
        invoice.setStatus(InvoiceStatus.CANCELLED);
        Invoice updated = invoiceRepository.save(invoice);
        log.info("Hóa đơn {} đã bị hủy bởi {}", updated.getInvoiceNumber(), authenticatedUser.getEmail());
        auditLogService.logAction("Invoice", updated.getId().toString(), "CANCEL", oldStatus.name(), InvoiceStatus.CANCELLED.name(), authenticatedUser);
        return InvoiceDTOMapper.fromInvoice(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerDebtResponse> getDebtReport() {
        List<Invoice> unpaidInvoices = invoiceRepository.findAll().stream()
                .filter(i -> i.getStatus() == InvoiceStatus.ISSUED || i.getStatus() == InvoiceStatus.OVERDUE)
                .collect(Collectors.toList());

        LocalDate today = LocalDate.now();
        Map<Customer, List<Invoice>> customerInvoicesMap = unpaidInvoices.stream()
                .filter(i -> i.getCustomer() != null && !i.getCustomer().isDeleted())
                .collect(Collectors.groupingBy(Invoice::getCustomer));

        List<CustomerDebtResponse> report = new ArrayList<>();

        for (Map.Entry<Customer, List<Invoice>> entry : customerInvoicesMap.entrySet()) {
            Customer customer = entry.getKey();
            List<Invoice> customerInvoices = entry.getValue();

            BigDecimal totalDebt = BigDecimal.ZERO;
            BigDecimal notDue = BigDecimal.ZERO;
            BigDecimal overdue30 = BigDecimal.ZERO;
            BigDecimal overdue60 = BigDecimal.ZERO;
            BigDecimal overdue90 = BigDecimal.ZERO;
            long count = 0;

            for (Invoice inv : customerInvoices) {
                BigDecimal paid = paymentRepository.sumAmountByInvoiceIdAndStatus(inv.getId(), PaymentStatus.CONFIRMED);
                BigDecimal remaining = inv.getTotalAmount().subtract(paid).max(BigDecimal.ZERO);

                if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                    totalDebt = totalDebt.add(remaining);
                    count++;

                    if (inv.getDueDate() == null || !today.isAfter(inv.getDueDate())) {
                        notDue = notDue.add(remaining);
                    } else {
                        long daysOverdue = ChronoUnit.DAYS.between(inv.getDueDate(), today);
                        if (daysOverdue <= 30) {
                            overdue30 = overdue30.add(remaining);
                        } else if (daysOverdue <= 60) {
                            overdue60 = overdue60.add(remaining);
                        } else {
                            overdue90 = overdue90.add(remaining);
                        }
                    }
                }
            }

            if (totalDebt.compareTo(BigDecimal.ZERO) > 0) {
                report.add(CustomerDebtResponse.builder()
                        .customerId(customer.getId())
                        .customerName(customer.getName())
                        .customerEmail(customer.getEmail())
                        .customerPhone(customer.getPhone())
                        .totalDebt(totalDebt)
                        .notDue(notDue)
                        .overdue30(overdue30)
                        .overdue60(overdue60)
                        .overdue90(overdue90)
                        .unpaidInvoicesCount(count)
                        .build());
            }
        }

        report.sort((a, b) -> b.getTotalDebt().compareTo(a.getTotalDebt()));
        return report;
    }

    @Override
    public void sendDebtReminder(Long customerId, User authenticatedUser) {
        Customer customer = customerRepository.findById(customerId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ApiException("Không tìm thấy khách hàng với mã ID: " + customerId));

        if (customer.getEmail() == null || customer.getEmail().trim().isEmpty()) {
            throw new ApiException("Khách hàng này chưa có địa chỉ email để gửi thông báo nhắc nợ.");
        }

        List<CustomerDebtResponse> report = getDebtReport();
        CustomerDebtResponse debtInfo = report.stream()
                .filter(r -> r.getCustomerId().equals(customerId))
                .findFirst()
                .orElseThrow(() -> new ApiException("Khách hàng hiện không có công nợ quá hạn cần nhắc."));

        BigDecimal overdueTotal = debtInfo.getOverdue30().add(debtInfo.getOverdue60()).add(debtInfo.getOverdue90());
        NumberFormat fmt = new DecimalFormat("#,###");

        emailService.sendDebtReminderEmail(
                customer.getName(),
                customer.getEmail(),
                fmt.format(debtInfo.getTotalDebt()),
                fmt.format(overdueTotal)
        );

        log.info("Email nhắc nợ đã được gửi tới khách hàng {} ({}) bởi {}",
                customer.getName(), customer.getEmail(), authenticatedUser.getEmail());
    }

    private String generateUniqueInvoiceNumber() {
        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        for (int i = 0; i < 10; i++) {
            int randomNum = (int) (Math.random() * 9000) + 1000;
            String invoiceNumber = "INV-" + datePrefix + "-" + randomNum;
            if (invoiceRepository.findByInvoiceNumber(invoiceNumber).isEmpty()) {
                return invoiceNumber;
            }
        }
        return "INV-" + datePrefix + "-" + (System.currentTimeMillis() % 10000);
    }
}
