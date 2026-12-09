package vn.java.b2bsystem.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.java.b2bsystem.enumeration.BillingCycle;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class SubscriptionCreateRequest {
    @NotNull(message = "Mã khách hàng không được để trống")
    private Long customerId;

    // Tương thích ngược cho client gửi 1 dịch vụ đơn lẻ
    private Long serviceId;

    @NotNull(message = "Chu kỳ thanh toán không được để trống")
    private BillingCycle billingCycle;

    // Tương thích ngược cho client gửi 1 dịch vụ đơn lẻ
    private BigDecimal contractedPrice;

    private LocalDate startDate;

    private LocalDate endDate;

    // Chuẩn Multi-Item Subscription: danh sách dịch vụ x số lượng x đơn giá ký kết
    @Valid
    private List<SubscriptionItemRequest> items;

    // Thuê bao Trả trước (Prepaid): xuất hóa đơn kỳ đầu ngay khi tạo hợp đồng
    private Boolean generateFirstInvoice;

    // Nếu generateFirstInvoice = true: phát hành & gửi email ngay (ISSUED) hay tạo Bản nháp (DRAFT)
    private Boolean issueFirstInvoiceImmediately;
}
