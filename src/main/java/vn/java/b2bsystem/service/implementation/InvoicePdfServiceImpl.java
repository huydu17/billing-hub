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
    private static final Color HEADER_LIGHT_BLUE = new Color(240, 245, 255);
    private static final Color DARK_TEXT = new Color(38, 38, 38);
    private static final Color MUTED_TEXT = new Color(115, 115, 115);
    private static final Color LIGHT_BG = new Color(250, 250, 250);
    private static final Color BORDER_GRAY = new Color(232, 232, 232);
    private static final Color ROW_DIVIDER = new Color(240, 240, 240);
    private static final Color ACCENT_RED = new Color(245, 34, 45);
    private static final Color ACCENT_GREEN = new Color(82, 196, 26);

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final List<String> REGULAR_FONT_PATHS = List.of(
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "C:/Windows/Fonts/segoeui.ttf",
            "/usr/share/fonts/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/freefont/FreeSans.ttf"
    );

    private static final List<String> BOLD_FONT_PATHS = List.of(
            "C:/Windows/Fonts/arialbd.ttf",
            "C:/Windows/Fonts/tahomabd.ttf",
            "C:/Windows/Fonts/segoeuib.ttf",
            "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf",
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
            Font tableHeaderFont = new Font(boldBase, 9.5f, Font.NORMAL, DARK_TEXT);
            Font totalLabelFont = new Font(boldBase, 11, Font.NORMAL, DARK_TEXT);
            Font totalValueFont = new Font(boldBase, 13, Font.NORMAL, ACCENT_RED);

            // 1. Header: Company Info & Invoice Metadata (đồng bộ 1-1 với InvoiceDetail.tsx)
            PdfPTable headerTable = new PdfPTable(new float[]{0.95f, 1.3f});
            headerTable.setWidthPercentage(100);
            headerTable.setSpacingAfter(14f);

            PdfPCell companyCell = noBorderCell();
            Paragraph brandP = new Paragraph("BILLING HUB", brandFont);
            brandP.setSpacingAfter(4f);
            companyCell.addElement(brandP);

            String companyName = setting != null && setting.getCompanyName() != null && !setting.getCompanyName().isBlank()
                    ? setting.getCompanyName()
                    : "TỔNG CÔNG TY DỊCH VỤ VIỄN THÔNG & ĐIỆN TOÁN";
            String companyAddress = setting != null && setting.getAddress() != null && !setting.getAddress().isBlank()
                    ? setting.getAddress()
                    : "Tòa nhà Công nghệ số, Quận Cầu Giấy, Hà Nội";
            String companyTax = setting != null && setting.getTaxCode() != null && !setting.getTaxCode().isBlank()
                    ? setting.getTaxCode()
                    : "0101234567";
            String companyPhone = setting != null && setting.getPhone() != null && !setting.getPhone().isBlank()
                    ? setting.getPhone()
                    : "1800 1260";

            Paragraph compInfo = new Paragraph();
            compInfo.setLeading(14.5f);
            compInfo.add(new Chunk(companyName + "\n", boldFont));
            compInfo.add(new Chunk(companyAddress + "\n", mutedFont));
            compInfo.add(new Chunk("Hotline hỗ trợ: " + companyPhone + "\n", mutedFont));
            compInfo.add(new Chunk("Mã số thuế: " + companyTax, mutedFont));
            companyCell.addElement(compInfo);

            PdfPCell metaCell = noBorderCell();
            metaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            boolean isDraft = invoice.getStatus() == InvoiceStatus.DRAFT;
            String headerTitle = isDraft ? "HÓA ĐƠN NHÁP (CHƯA PHÁT HÀNH)" : "HÓA ĐƠN CƯỚC PHÍ DỊCH VỤ";
            Font draftTitleFont = isDraft
                    ? new Font(boldBase, 12.5f, Font.NORMAL, new Color(212, 107, 8))
                    : titleFont;
            Paragraph titleP = new Paragraph(headerTitle, draftTitleFont);
            titleP.setAlignment(Element.ALIGN_RIGHT);
            titleP.setSpacingAfter(6f);
            metaCell.addElement(titleP);

            Paragraph metaP = new Paragraph();
            metaP.setAlignment(Element.ALIGN_RIGHT);
            metaP.setLeading(15f);
            metaP.add(new Chunk("Số hóa đơn: ", mutedFont));
            metaP.add(new Chunk(safe(invoice.getInvoiceNumber()) + "\n", new Font(boldBase, 10.5f, Font.NORMAL, PRIMARY_BLUE)));
            metaP.add(new Chunk("Trạng thái: ", mutedFont));
            metaP.add(new Chunk(translateStatus(invoice.getStatus()) + "\n", statusFont(boldBase, invoice.getStatus())));
            metaP.add(new Chunk("Kỳ cước: ", mutedFont));
            metaP.add(new Chunk(safe(invoice.getBillingPeriod()) + "\n", boldFont));
            metaP.add(new Chunk(isDraft ? "Ngày lập dự kiến: " : "Ngày phát hành: ", mutedFont));
            metaP.add(new Chunk(formatDate(invoice.getIssueDate()) + "\n", boldFont));
            metaP.add(new Chunk("Hạn thanh toán: ", mutedFont));
            Font dueFont = invoice.getStatus() == InvoiceStatus.OVERDUE
                    ? new Font(boldBase, 9.5f, Font.NORMAL, ACCENT_RED)
                    : boldFont;
            metaP.add(new Chunk(formatDate(invoice.getDueDate()), dueFont));
            metaCell.addElement(metaP);

            headerTable.addCell(companyCell);
            headerTable.addCell(metaCell);
            document.add(headerTable);

            // Subtle horizontal divider (giống 1px solid #e8e8e8 trên FE)
            PdfPTable divider = new PdfPTable(1);
            divider.setWidthPercentage(100);
            divider.setSpacingAfter(16f);
            PdfPCell lineCell = new PdfPCell(new Phrase(""));
            lineCell.setBorder(Rectangle.BOTTOM);
            lineCell.setBorderColorBottom(BORDER_GRAY);
            lineCell.setBorderWidthBottom(0.8f);
            lineCell.setFixedHeight(1f);
            divider.addCell(lineCell);
            document.add(divider);

            // 2. Customer Info Block (3 hàng chuẩn Descriptions của Ant Design)
            Paragraph custTitle = new Paragraph("THÔNG TIN KHÁCH HÀNG DOANH NGHIỆP", sectionFont);
            custTitle.setSpacingAfter(8f);
            document.add(custTitle);

            Customer customer = invoice.getCustomer();
            PdfPTable custTable = new PdfPTable(new float[]{1.1f, 2.0f, 1.0f, 1.5f});
            custTable.setWidthPercentage(100);
            custTable.setSpacingAfter(20f);

            // Row 1: Tên khách hàng (full width)
            custTable.addCell(styledInfoCell("Tên khách hàng", mutedFont, LIGHT_BG, 1));
            custTable.addCell(styledInfoCell(customer != null ? safe(customer.getName()) : "N/A", boldFont, Color.WHITE, 3));
            // Row 2: Email | Số điện thoại
            custTable.addCell(styledInfoCell("Email liên hệ", mutedFont, LIGHT_BG, 1));
            custTable.addCell(styledInfoCell(
                    customer != null && customer.getEmail() != null && !customer.getEmail().isBlank() ? customer.getEmail() : "Chưa cập nhật",
                    normalFont, Color.WHITE, 1));
            custTable.addCell(styledInfoCell("Số điện thoại", mutedFont, LIGHT_BG, 1));
            custTable.addCell(styledInfoCell(
                    customer != null && customer.getPhone() != null && !customer.getPhone().isBlank() ? customer.getPhone() : "Chưa cập nhật",
                    normalFont, Color.WHITE, 1));
            // Row 3: Địa chỉ (full width)
            custTable.addCell(styledInfoCell("Địa chỉ", mutedFont, LIGHT_BG, 1));
            custTable.addCell(styledInfoCell(
                    customer != null && customer.getAddress() != null && !customer.getAddress().isBlank() ? customer.getAddress() : "Chưa cập nhật",
                    normalFont, Color.WHITE, 3));
            document.add(custTable);

            // 3. Invoice Items Table (6 cột đồng bộ 1-1 với Web)
            PdfPTable itemsTable = new PdfPTable(new float[]{0.65f, 3.75f, 0.75f, 1.7f, 0.95f, 1.7f});
            itemsTable.setWidthPercentage(100);
            itemsTable.setSpacingAfter(18f);

            addTableHeader(itemsTable, "STT", Element.ALIGN_CENTER, tableHeaderFont);
            addTableHeader(itemsTable, "Tên dịch vụ", Element.ALIGN_LEFT, tableHeaderFont);
            addTableHeader(itemsTable, "SL", Element.ALIGN_CENTER, tableHeaderFont);
            addTableHeader(itemsTable, "Đơn giá (VNĐ)", Element.ALIGN_RIGHT, tableHeaderFont);
            addTableHeader(itemsTable, "VAT (%)", Element.ALIGN_CENTER, tableHeaderFont);
            addTableHeader(itemsTable, "Tiền hàng (VNĐ)", Element.ALIGN_RIGHT, tableHeaderFont);

            Collection<InvoiceItem> items = invoice.getItems();
            if (items != null && !items.isEmpty()) {
                int idx = 1;
                for (InvoiceItem item : items) {
                    addItemCell(itemsTable, String.valueOf(idx++), Element.ALIGN_CENTER, mutedFont);
                    String serviceTitle = (item.getService() != null && item.getService().getName() != null && !item.getService().getName().isBlank())
                            ? item.getService().getName()
                            : safe(item.getDescription());
                    String serviceDesc = (item.getService() != null && item.getService().getDescription() != null && !item.getService().getDescription().isBlank())
                            ? item.getService().getDescription()
                            : null;
                    addServiceItemCell(itemsTable, serviceTitle, serviceDesc, boldFont, mutedFont);
                    addItemCell(itemsTable, String.valueOf(item.getQuantity() != null ? item.getQuantity() : 1),
                            Element.ALIGN_CENTER, normalFont);
                    addItemCell(itemsTable, formatCurrency(item.getUnitPrice()) + " đ", Element.ALIGN_RIGHT, normalFont);
                    BigDecimal itemVat = item.getTaxRate() != null
                            ? item.getTaxRate()
                            : (item.getService() != null && item.getService().getTaxRate() != null
                                ? item.getService().getTaxRate()
                                : (invoice.getTaxRate() != null ? invoice.getTaxRate() : BigDecimal.valueOf(10)));
                    addItemCell(itemsTable, itemVat.stripTrailingZeros().toPlainString() + "%",
                            Element.ALIGN_CENTER, new Font(boldBase, 9f, Font.NORMAL, PRIMARY_BLUE));
                    addItemCell(itemsTable, formatCurrency(item.getAmount()) + " đ", Element.ALIGN_RIGHT, boldFont);
                }
            } else {
                PdfPCell emptyCell = new PdfPCell(new Phrase("Không có dòng chi tiết", mutedFont));
                emptyCell.setColspan(6);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                emptyCell.setPadding(14f);
                emptyCell.setBorder(Rectangle.BOTTOM);
                emptyCell.setBorderColorBottom(ROW_DIVIDER);
                itemsTable.addCell(emptyCell);
            }
            document.add(itemsTable);

            // 4. Summary Totals (Right Aligned — đồng bộ 1-1 với FE)
            PdfPTable summaryWrapper = new PdfPTable(new float[]{1.05f, 1.0f});
            summaryWrapper.setWidthPercentage(100);
            summaryWrapper.setSpacingAfter(24f);

            summaryWrapper.addCell(noBorderCell());

            PdfPTable totalsTable = new PdfPTable(new float[]{1.25f, 1.0f});
            totalsTable.setWidthPercentage(100);
            addTotalRow(totalsTable, "Cộng tiền hàng (chưa VAT):", formatCurrency(invoice.getSubtotal()) + " đ", mutedFont, normalFont, false);
            if (invoice.getDiscount() != null && invoice.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
                addTotalRow(totalsTable, "Chiết khấu giảm trừ:", "-" + formatCurrency(invoice.getDiscount()) + " đ",
                        new Font(regularBase, 9.5f, Font.NORMAL, ACCENT_GREEN),
                        new Font(regularBase, 9.5f, Font.NORMAL, ACCENT_GREEN), false);
            }
            addTotalRow(totalsTable, "Tổng tiền thuế VAT:", formatCurrency(invoice.getTaxAmount()) + " đ", mutedFont, normalFont, false);
            addTotalRow(totalsTable, "Tổng thanh toán:", formatCurrency(invoice.getTotalAmount()) + " đ",
                    totalLabelFont, totalValueFont, true);

            PdfPCell totalsCell = noBorderCell();
            totalsCell.addElement(totalsTable);
            summaryWrapper.addCell(totalsCell);
            document.add(summaryWrapper);

            // 5. Footer & Bank Info (đồng bộ 1-1 với FE, giãn dòng thoáng không bị dính chữ)
            PdfPTable footerDivider = new PdfPTable(1);
            footerDivider.setWidthPercentage(100);
            footerDivider.setSpacingAfter(12f);
            PdfPCell fLine = new PdfPCell(new Phrase(""));
            fLine.setBorder(Rectangle.BOTTOM);
            fLine.setBorderColorBottom(ROW_DIVIDER);
            fLine.setBorderWidthBottom(0.8f);
            fLine.setFixedHeight(1f);
            footerDivider.addCell(fLine);
            document.add(footerDivider);

            String bankInfoText;
            if (setting != null && setting.getBankInfo() != null && !setting.getBankInfo().isBlank()) {
                bankInfoText = setting.getBankInfo();
            } else if (setting != null && setting.getBankAccount() != null && !setting.getBankAccount().isBlank()) {
                String bName = setting.getBankName() != null ? setting.getBankName() : "";
                bankInfoText = bName.isBlank() ? setting.getBankAccount() : setting.getBankAccount() + " - " + bName;
            } else {
                bankInfoText = "0123456789 - Ngân hàng TMCP Ngoại Thương Việt Nam (Vietcombank)";
            }

            if (invoice.getNotes() != null && !invoice.getNotes().isBlank()) {
                Paragraph noteP = new Paragraph();
                noteP.setLeading(15f);
                noteP.setSpacingAfter(4f);
                noteP.add(new Chunk("Ghi chú: ", boldFont));
                noteP.add(new Chunk(invoice.getNotes(), normalFont));
                document.add(noteP);
            }

            Paragraph dueNoteP = new Paragraph();
            dueNoteP.setLeading(15f);
            dueNoteP.setSpacingAfter(4f);
            dueNoteP.add(new Chunk("Vui lòng hoàn tất thanh toán trước ngày ", mutedFont));
            dueNoteP.add(new Chunk(formatDate(invoice.getDueDate()), boldFont));
            dueNoteP.add(new Chunk(" để đảm bảo dịch vụ không bị gián đoạn.", mutedFont));
            document.add(dueNoteP);

            Paragraph bankP = new Paragraph();
            bankP.setLeading(15f);
            bankP.add(new Chunk("Thông tin thụ hưởng: ", mutedFont));
            bankP.add(new Chunk(bankInfoText, boldFont));
            document.add(bankP);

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

    private PdfPCell styledInfoCell(String text, Font font, Color bg, int colspan) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setColspan(colspan);
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_GRAY);
        cell.setBorderWidth(0.6f);
        cell.setPaddingTop(7f);
        cell.setPaddingBottom(7f);
        cell.setPaddingLeft(10f);
        cell.setPaddingRight(10f);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    private void addTableHeader(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(HEADER_LIGHT_BLUE);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColorBottom(PRIMARY_BLUE);
        cell.setBorderWidthBottom(1.6f);
        cell.setPaddingTop(9f);
        cell.setPaddingBottom(9f);
        cell.setPaddingLeft(8f);
        cell.setPaddingRight(8f);
        table.addCell(cell);
    }

    private void addServiceItemCell(PdfPTable table, String title, String description, Font titleFont, Font descFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(Color.WHITE);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColorBottom(ROW_DIVIDER);
        cell.setBorderWidthBottom(0.8f);
        cell.setPaddingTop(9f);
        cell.setPaddingBottom(9f);
        cell.setPaddingLeft(8f);
        cell.setPaddingRight(8f);

        Paragraph titleP = new Paragraph(title, titleFont);
        titleP.setLeading(13.5f);
        cell.addElement(titleP);

        if (description != null && !description.isBlank()) {
            Paragraph descP = new Paragraph(description, descFont);
            descP.setLeading(12f);
            descP.setSpacingBefore(3f);
            cell.addElement(descP);
        }
        table.addCell(cell);
    }

    private void addItemCell(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(Color.WHITE);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColorBottom(ROW_DIVIDER);
        cell.setBorderWidthBottom(0.8f);
        cell.setPaddingTop(9f);
        cell.setPaddingBottom(9f);
        cell.setPaddingLeft(8f);
        cell.setPaddingRight(8f);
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
        if (status == InvoiceStatus.DRAFT) {
            return new Font(boldBase, 9.5f, Font.NORMAL, new Color(212, 107, 8));
        }
        return new Font(boldBase, 9.5f, Font.NORMAL, MUTED_TEXT);
    }

    private String translateStatus(InvoiceStatus status) {
        if (status == null) return "-";
        return switch (status) {
            case DRAFT -> "Bản nháp (Chưa phát hành)";
            case ISSUED -> "Đã phát hành";
            case PAID -> "Đã thanh toán";
            case OVERDUE -> "Quá hạn thanh toán";
            case CANCELLED -> "Đã hủy";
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
