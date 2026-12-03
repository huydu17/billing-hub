package vn.java.b2bsystem.service.implementation;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.entity.InvoiceItem;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.service.InvoicePdfService;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvoicePdfServiceImpl implements InvoicePdfService {

    private static final Color PRIMARY_BLUE = new Color(24, 144, 255);
    private static final Color DARK_TEXT = new Color(38, 38, 38);
    private static final Color MUTED_TEXT = new Color(115, 115, 115);
    private static final Color LIGHT_BG = new Color(245, 248, 255);
    private static final Color ZEBRA_BG = new Color(250, 250, 250);
    private static final Color BORDER_GRAY = new Color(225, 229, 235);
    private static final Color ACCENT_RED = new Color(207, 19, 34);
    private static final Color ACCENT_GREEN = new Color(56, 158, 13);

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final List<String> REGULAR_FONT_PATHS = List.of(
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "C:/Windows/Fonts/segoeui.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/freefont/FreeSans.ttf"
    );

    private static final List<String> BOLD_FONT_PATHS = List.of(
            "C:/Windows/Fonts/arialbd.ttf",
            "C:/Windows/Fonts/tahomabd.ttf",
            "C:/Windows/Fonts/segoeuib.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
            "/usr/share/fonts/truetype/freefont/FreeSansBold.ttf"
    );

    private final InvoiceRepository invoiceRepository;
    private final SystemSettingRepository systemSettingRepository;

    @Override
    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ApiException("Không tìm thấy hóa đơn với mã ID: " + invoiceId));
        // Force initialize lazy items inside transaction
        if (invoice.getItems() != null) {
            invoice.getItems().size();
        }
        return generateInvoicePdf(invoice);
    }

    @Override
    public byte[] generateInvoicePdf(Invoice invoice) {
        if (invoice == null) {
            throw new ApiException("Dữ liệu hóa đơn không hợp lệ để xuất PDF.");
        }

        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc().orElse(null);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            BaseFont regularBase = loadUnicodeFont(REGULAR_FONT_PATHS);
            BaseFont boldBase = loadUnicodeFont(BOLD_FONT_PATHS);
            if (boldBase == null) {
                boldBase = regularBase;
            }

            Font brandFont = new Font(boldBase, 18, Font.NORMAL, PRIMARY_BLUE);
            Font titleFont = new Font(boldBase, 15, Font.NORMAL, DARK_TEXT);
            Font sectionFont = new Font(boldBase, 10, Font.NORMAL, PRIMARY_BLUE);
            Font boldFont = new Font(boldBase, 9.5f, Font.NORMAL, DARK_TEXT);
            Font normalFont = new Font(regularBase, 9.5f, Font.NORMAL, DARK_TEXT);
            Font mutedFont = new Font(regularBase, 8.5f, Font.NORMAL, MUTED_TEXT);
            Font tableHeaderFont = new Font(boldBase, 9.5f, Font.NORMAL, Color.WHITE);
            Font totalLabelFont = new Font(boldBase, 11, Font.NORMAL, DARK_TEXT);
            Font totalValueFont = new Font(boldBase, 12.5f, Font.NORMAL, ACCENT_RED);

            // 1. Header: Company Info & Invoice Metadata
            PdfPTable headerTable = new PdfPTable(new float[]{1.25f, 1.0f});
            headerTable.setWidthPercentage(100);
            headerTable.setSpacingAfter(14f);

            PdfPCell companyCell = noBorderCell();
            companyCell.addElement(new Paragraph("BILLING HUB", brandFont));
            String companyName = setting != null && setting.getCompanyName() != null
                    ? setting.getCompanyName()
                    : "CÔNG TY TNHH CÔNG NGHỆ BILLINGHUB VIỆT NAM";
            String companyAddress = setting != null && setting.getAddress() != null
                    ? setting.getAddress()
                    : "Hà Nội, Việt Nam";
            String companyTax = setting != null && setting.getTaxCode() != null
                    ? setting.getTaxCode()
                    : "0101234567";
            String companyPhone = setting != null && setting.getPhone() != null
                    ? setting.getPhone()
                    : "1800 1260";
            String companyEmail = setting != null && setting.getEmail() != null
                    ? setting.getEmail()
                    : "support@billinghub.vn";

            Paragraph compInfo = new Paragraph();
            compInfo.setSpacingBefore(4f);
            compInfo.setLeading(13.5f);
            compInfo.add(new Chunk(companyName + "\n", boldFont));
            compInfo.add(new Chunk("MST: " + companyTax + "\n", mutedFont));
            compInfo.add(new Chunk("Địa chỉ: " + companyAddress + "\n", mutedFont));
            compInfo.add(new Chunk("Hotline: " + companyPhone + " | Email: " + companyEmail, mutedFont));
            companyCell.addElement(compInfo);

            PdfPCell metaCell = noBorderCell();
            metaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph titleP = new Paragraph("HÓA ĐƠN CƯỚC PHÍ DỊCH VỤ", titleFont);
            titleP.setAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(titleP);

            Paragraph metaP = new Paragraph();
            metaP.setAlignment(Element.ALIGN_RIGHT);
            metaP.setSpacingBefore(6f);
            metaP.setLeading(14f);
            metaP.add(new Chunk("Số hóa đơn: ", mutedFont));
            metaP.add(new Chunk(safe(invoice.getInvoiceNumber()) + "\n", new Font(boldBase, 10, Font.NORMAL, PRIMARY_BLUE)));
            metaP.add(new Chunk("Kỳ cước: ", mutedFont));
            metaP.add(new Chunk(safe(invoice.getBillingPeriod()) + "\n", boldFont));
            metaP.add(new Chunk("Ngày phát hành: ", mutedFont));
            metaP.add(new Chunk(formatDate(invoice.getIssueDate()) + "\n", normalFont));
            metaP.add(new Chunk("Hạn thanh toán: ", mutedFont));
            Font dueFont = invoice.getStatus() == InvoiceStatus.OVERDUE
                    ? new Font(boldBase, 9.5f, Font.NORMAL, ACCENT_RED)
                    : boldFont;
            metaP.add(new Chunk(formatDate(invoice.getDueDate()) + "\n", dueFont));
            metaP.add(new Chunk("Trạng thái: ", mutedFont));
            metaP.add(new Chunk(translateStatus(invoice.getStatus()), statusFont(boldBase, invoice.getStatus())));
            metaCell.addElement(metaP);

            headerTable.addCell(companyCell);
            headerTable.addCell(metaCell);
            document.add(headerTable);

            // Divider line
            PdfPTable divider = new PdfPTable(1);
            divider.setWidthPercentage(100);
            divider.setSpacingAfter(14f);
            PdfPCell lineCell = new PdfPCell(new Phrase(""));
            lineCell.setBorder(Rectangle.BOTTOM);
            lineCell.setBorderColorBottom(PRIMARY_BLUE);
            lineCell.setBorderWidthBottom(1.5f);
            lineCell.setFixedHeight(2f);
            divider.addCell(lineCell);
            document.add(divider);

            // 2. Customer Info Block
            Paragraph custTitle = new Paragraph("THÔNG TIN KHÁCH HÀNG", sectionFont);
            custTitle.setSpacingAfter(6f);
            document.add(custTitle);

            Customer customer = invoice.getCustomer();
            PdfPTable custTable = new PdfPTable(new float[]{1.0f, 2.2f, 1.0f, 1.8f});
            custTable.setWidthPercentage(100);
            custTable.setSpacingAfter(16f);

            addInfoRow(custTable, "Khách hàng:", customer != null ? safe(customer.getName()) : "N/A",
                    "Điện thoại:", customer != null ? safe(customer.getPhone()) : "-", boldFont, normalFont);
            addInfoRow(custTable, "Email:", customer != null ? safe(customer.getEmail()) : "-",
                    "Địa chỉ:", customer != null ? safe(customer.getAddress()) : "-", boldFont, normalFont);
            document.add(custTable);

            // 3. Invoice Items Table
            Paragraph itemsTitle = new Paragraph("CHI TIẾT CƯỚC PHÍ / DỊCH VỤ", sectionFont);
            itemsTitle.setSpacingAfter(6f);
            document.add(itemsTitle);

            PdfPTable itemsTable = new PdfPTable(new float[]{0.6f, 4.2f, 0.8f, 1.8f, 1.9f});
            itemsTable.setWidthPercentage(100);
            itemsTable.setSpacingAfter(14f);

            addTableHeader(itemsTable, "STT", Element.ALIGN_CENTER, tableHeaderFont);
            addTableHeader(itemsTable, "Nội dung cước / Dịch vụ", Element.ALIGN_LEFT, tableHeaderFont);
            addTableHeader(itemsTable, "SL", Element.ALIGN_CENTER, tableHeaderFont);
            addTableHeader(itemsTable, "Đơn giá (VNĐ)", Element.ALIGN_RIGHT, tableHeaderFont);
            addTableHeader(itemsTable, "Thành tiền (VNĐ)", Element.ALIGN_RIGHT, tableHeaderFont);

            Collection<InvoiceItem> items = invoice.getItems();
            if (items != null && !items.isEmpty()) {
                int idx = 1;
                for (InvoiceItem item : items) {
                    Color rowBg = (idx % 2 == 0) ? ZEBRA_BG : Color.WHITE;
                    addItemCell(itemsTable, String.valueOf(idx++), Element.ALIGN_CENTER, normalFont, rowBg);
                    String desc = safe(item.getDescription());
                    if (item.getService() != null && item.getService().getName() != null
                            && !desc.contains(item.getService().getName())) {
                        desc = desc + "\n(Gói: " + item.getService().getName() + ")";
                    }
                    addItemCell(itemsTable, desc, Element.ALIGN_LEFT, normalFont, rowBg);
                    addItemCell(itemsTable, String.valueOf(item.getQuantity() != null ? item.getQuantity() : 1),
                            Element.ALIGN_CENTER, normalFont, rowBg);
                    addItemCell(itemsTable, formatCurrency(item.getUnitPrice()), Element.ALIGN_RIGHT, normalFont, rowBg);
                    addItemCell(itemsTable, formatCurrency(item.getAmount()), Element.ALIGN_RIGHT, boldFont, rowBg);
                }
            } else {
                PdfPCell emptyCell = new PdfPCell(new Phrase("Không có chi tiết khoản cước", mutedFont));
                emptyCell.setColspan(5);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                emptyCell.setPadding(12f);
                emptyCell.setBorderColor(BORDER_GRAY);
                itemsTable.addCell(emptyCell);
            }
            document.add(itemsTable);

            // 4. Summary Totals (Right Aligned)
            PdfPTable summaryWrapper = new PdfPTable(new float[]{1.1f, 1.0f});
            summaryWrapper.setWidthPercentage(100);
            summaryWrapper.setSpacingAfter(18f);

            PdfPCell notesCell = noBorderCell();
            if (invoice.getNotes() != null && !invoice.getNotes().isBlank()) {
                Paragraph noteP = new Paragraph();
                noteP.setLeading(13.5f);
                noteP.add(new Chunk("Ghi chú:\n", boldFont));
                noteP.add(new Chunk(invoice.getNotes(), mutedFont));
                notesCell.addElement(noteP);
            }
            summaryWrapper.addCell(notesCell);

            PdfPTable totalsTable = new PdfPTable(new float[]{1.2f, 1.1f});
            totalsTable.setWidthPercentage(100);
            addTotalRow(totalsTable, "Cộng tiền hàng:", formatCurrency(invoice.getSubtotal()) + " VNĐ", normalFont, normalFont, false);
            if (invoice.getDiscount() != null && invoice.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
                addTotalRow(totalsTable, "Chiết khấu:", "-" + formatCurrency(invoice.getDiscount()) + " VNĐ",
                        normalFont, new Font(regularBase, 9.5f, Font.NORMAL, ACCENT_GREEN), false);
            }
            String taxLabel = String.format("Thuế GTGT (VAT %s%%):",
                    invoice.getTaxRate() != null ? invoice.getTaxRate().stripTrailingZeros().toPlainString() : "10");
            addTotalRow(totalsTable, taxLabel, formatCurrency(invoice.getTaxAmount()) + " VNĐ", normalFont, normalFont, false);
            addTotalRow(totalsTable, "TỔNG THANH TOÁN:", formatCurrency(invoice.getTotalAmount()) + " VNĐ",
                    totalLabelFont, totalValueFont, true);

            PdfPCell totalsCell = noBorderCell();
            totalsCell.addElement(totalsTable);
            summaryWrapper.addCell(totalsCell);
            document.add(summaryWrapper);

            // 5. Payment Bank Info Box
            PdfPTable bankBox = new PdfPTable(1);
            bankBox.setWidthPercentage(100);
            bankBox.setSpacingAfter(14f);

            String bankName = setting != null && setting.getBankName() != null
                    ? setting.getBankName()
                    : "Ngân hàng TMCP Ngoại thương Việt Nam (Vietcombank)";
            String bankAccount = setting != null && setting.getBankAccount() != null
                    ? setting.getBankAccount()
                    : "0123456789";

            Paragraph bankP = new Paragraph();
            bankP.setLeading(14f);
            bankP.add(new Chunk("THÔNG TIN THANH TOÁN CHUYỂN KHOẢN\n", sectionFont));
            bankP.add(new Chunk("Đơn vị thụ hưởng: ", mutedFont));
            bankP.add(new Chunk(companyName + "\n", boldFont));
            bankP.add(new Chunk("Số tài khoản: ", mutedFont));
            bankP.add(new Chunk(bankAccount + " — " + bankName + "\n", boldFont));
            bankP.add(new Chunk("Nội dung chuyển khoản: ", mutedFont));
            bankP.add(new Chunk("TT " + safe(invoice.getInvoiceNumber()), new Font(boldBase, 9.5f, Font.NORMAL, PRIMARY_BLUE)));

            PdfPCell bankCell = new PdfPCell(bankP);
            bankCell.setBackgroundColor(LIGHT_BG);
            bankCell.setBorderColor(BORDER_GRAY);
            bankCell.setPadding(10f);
            bankBox.addCell(bankCell);
            document.add(bankBox);

            // 6. Footer
            Paragraph footer = new Paragraph(
                    "Vui lòng hoàn tất thanh toán trước ngày " + formatDate(invoice.getDueDate())
                            + " để đảm bảo dịch vụ không bị gián đoạn.\n"
                            + "Hóa đơn được tạo tự động bởi hệ thống BillingHub B2B Subscription Billing & CRM.",
                    mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setLeading(13f);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Lỗi khi tạo PDF cho hóa đơn {}: {}", invoice.getInvoiceNumber(), ex.getMessage(), ex);
            throw new ApiException("Không thể tạo tệp PDF cho hóa đơn: " + ex.getMessage());
        }
    }

    private BaseFont loadUnicodeFont(List<String> candidatePaths) {
        for (String path : candidatePaths) {
            File fontFile = new File(path);
            if (fontFile.exists() && fontFile.isFile()) {
                try {
                    return BaseFont.createFont(fontFile.getAbsolutePath(), BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception ex) {
                    log.debug("Không thể nạp font {}: {}", path, ex.getMessage());
                }
            }
        }
        try {
            log.warn("Không tìm thấy Unicode TTF font trên hệ thống, fallback sang Helvetica mặc định.");
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        } catch (Exception ex) {
            throw new ApiException("Không thể khởi tạo font PDF: " + ex.getMessage());
        }
    }

    private PdfPCell noBorderCell() {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(2f);
        return cell;
    }

    private void addInfoRow(PdfPTable table, String l1, String v1, String l2, String v2, Font labelFont, Font valueFont) {
        table.addCell(styledInfoCell(l1, labelFont, LIGHT_BG));
        table.addCell(styledInfoCell(v1, valueFont, Color.WHITE));
        table.addCell(styledInfoCell(l2, labelFont, LIGHT_BG));
        table.addCell(styledInfoCell(v2, valueFont, Color.WHITE));
    }

    private PdfPCell styledInfoCell(String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(6f);
        return cell;
    }

    private void addTableHeader(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(PRIMARY_BLUE);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(PRIMARY_BLUE);
        cell.setPadding(7f);
        table.addCell(cell);
    }

    private void addItemCell(PdfPTable table, String text, int align, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(6.5f);
        table.addCell(cell);
    }

    private void addTotalRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont, boolean highlightTop) {
        PdfPCell lCell = new PdfPCell(new Phrase(label, labelFont));
        PdfPCell vCell = new PdfPCell(new Phrase(value, valueFont));
        lCell.setHorizontalAlignment(Element.ALIGN_LEFT);
        vCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        lCell.setPadding(5f);
        vCell.setPadding(5f);

        if (highlightTop) {
            lCell.setBorder(Rectangle.TOP);
            vCell.setBorder(Rectangle.TOP);
            lCell.setBorderColorTop(DARK_TEXT);
            vCell.setBorderColorTop(DARK_TEXT);
            lCell.setBorderWidthTop(1.2f);
            vCell.setBorderWidthTop(1.2f);
            lCell.setPaddingTop(8f);
            vCell.setPaddingTop(8f);
        } else {
            lCell.setBorder(Rectangle.NO_BORDER);
            vCell.setBorder(Rectangle.NO_BORDER);
        }

        table.addCell(lCell);
        table.addCell(vCell);
    }

    private Font statusFont(BaseFont boldBase, InvoiceStatus status) {
        if (status == InvoiceStatus.PAID) {
            return new Font(boldBase, 9.5f, Font.NORMAL, ACCENT_GREEN);
        }
        if (status == InvoiceStatus.OVERDUE || status == InvoiceStatus.CANCELLED) {
            return new Font(boldBase, 9.5f, Font.NORMAL, ACCENT_RED);
        }
        if (status == InvoiceStatus.ISSUED) {
            return new Font(boldBase, 9.5f, Font.NORMAL, PRIMARY_BLUE);
        }
        return new Font(boldBase, 9.5f, Font.NORMAL, MUTED_TEXT);
    }

    private String translateStatus(InvoiceStatus status) {
        if (status == null) return "-";
        return switch (status) {
            case DRAFT -> "Bản nháp (DRAFT)";
            case ISSUED -> "Đã phát hành (ISSUED)";
            case PAID -> "Đã thanh toán (PAID)";
            case OVERDUE -> "Quá hạn (OVERDUE)";
            case CANCELLED -> "Đã hủy (CANCELLED)";
        };
    }

    private String formatCurrency(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(value);
    }

    private String formatDate(LocalDate date) {
        return date != null ? date.format(VN_DATE) : "-";
    }

    private String safe(String val) {
        return (val != null && !val.isBlank()) ? val : "-";
    }
}
