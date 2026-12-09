package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.dto.request.SubscriptionCreateRequest;
import vn.java.b2bsystem.dto.request.SubscriptionItemRequest;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.SubscriptionItem;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.ServiceRepository;
import vn.java.b2bsystem.repository.SubscriptionItemRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.implementation.SubscriptionServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private SubscriptionItemRepository subscriptionItemRepository;
    @Mock
    private InvoiceService invoiceService;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private CustomerActivityRepository customerActivityRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    private User saleUser;
    private Customer leadCustomer;
    private Service cloudServer;
    private Service hsmCa;
    private Service inactiveService;

    @BeforeEach
    void setUp() {
        saleUser = User.builder()
                .id(2L)
                .email("sale@billinghub.vn")
                .firstName("Sale")
                .lastName("Rep")
                .build();

        leadCustomer = Customer.builder()
                .id(10L)
                .name("Công ty TNHH Sao Việt")
                .email("billing@saoviet.vn")
                .type(CustomerType.ENTERPRISE)
                .status(CustomerStatus.LEAD)
                .isDeleted(false)
                .build();

        cloudServer = Service.builder()
                .id(101L)
                .name("Cloud Server Enterprise")
                .price(new BigDecimal("4500000.00"))
                .taxRate(new BigDecimal("10.00"))
                .isActive(true)
                .build();

        hsmCa = Service.builder()
                .id(102L)
                .name("Chữ ký số Cloud HSM CA")
                .price(new BigDecimal("1750000.00"))
                .taxRate(new BigDecimal("10.00"))
                .isActive(true)
                .build();

        inactiveService = Service.builder()
                .id(103L)
                .name("Gói dịch vụ cũ đã ngừng")
                .price(new BigDecimal("500000.00"))
                .taxRate(new BigDecimal("10.00"))
                .isActive(false)
                .build();
    }

    @Test
    @DisplayName("Tạo thuê bao đa dịch vụ tính đúng tổng tiền, lưu N items và chuyển LEAD -> ACTIVE")
    void createSubscription_MultiItem_CalculatesTotalAndActivatesLeadCustomer() {
        LocalDate startDate = LocalDate.of(2026, 12, 1);

        SubscriptionItemRequest item1 = new SubscriptionItemRequest();
        item1.setServiceId(101L);
        item1.setQuantity(2);
        item1.setUnitPrice(new BigDecimal("4000000.00")); // Giá đàm phán: 2 x 4,000,000 = 8,000,000

        SubscriptionItemRequest item2 = new SubscriptionItemRequest();
        item2.setServiceId(102L);
        item2.setQuantity(3);
        item2.setUnitPrice(null); // Dùng giá niêm yết: 3 x 1,750,000 = 5,250,000

        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);
        req.setStartDate(startDate);
        req.setItems(List.of(item1, item2));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));
        when(serviceRepository.findById(101L)).thenReturn(Optional.of(cloudServer));
        when(serviceRepository.findById(102L)).thenReturn(Optional.of(hsmCa));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            s.setId(500L);
            return s;
        });
        when(subscriptionItemRepository.save(any(SubscriptionItem.class))).thenAnswer(inv -> inv.getArgument(0));

        Subscription result = subscriptionService.createSubscription(req, saleUser);

        assertNotNull(result);
        assertEquals(500L, result.getId());
        assertEquals(0, new BigDecimal("13250000.00").compareTo(result.getContractedPrice()));
        assertEquals(LocalDate.of(2027, 1, 1), result.getNextBillDate());
        assertEquals(SubscriptionStatus.ACTIVE, result.getStatus());
        assertEquals(2, result.getItems().size());
        assertEquals(cloudServer, result.getService());
        assertEquals(CustomerStatus.ACTIVE, leadCustomer.getStatus());

        verify(subscriptionItemRepository, times(2)).save(any(SubscriptionItem.class));
        verify(customerRepository, times(1)).save(leadCustomer);
        verify(customerActivityRepository, times(1)).save(any());
        verify(auditLogService, times(1)).logAction(eq("Subscription"), eq("500"), eq("CREATE"), isNull(), anyString(), eq(saleUser));
    }

    @Test
    @DisplayName("Tạo thuê bao theo format legacy (serviceId đơn lẻ) vẫn tương thích và tạo 1 item")
    void createSubscription_LegacySingleServiceFallback_Success() {
        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setServiceId(101L);
        req.setBillingCycle(BillingCycle.QUARTERLY);
        req.setContractedPrice(new BigDecimal("12000000.00"));
        req.setStartDate(LocalDate.of(2026, 10, 1));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));
        when(serviceRepository.findById(101L)).thenReturn(Optional.of(cloudServer));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            s.setId(501L);
            return s;
        });
        when(subscriptionItemRepository.save(any(SubscriptionItem.class))).thenAnswer(inv -> inv.getArgument(0));

        Subscription result = subscriptionService.createSubscription(req, saleUser);

        assertEquals(1, result.getItems().size());
        assertEquals(1, result.getItems().get(0).getQuantity());
        assertEquals(0, new BigDecimal("12000000.00").compareTo(result.getContractedPrice()));
        assertEquals(LocalDate.of(2027, 1, 1), result.getNextBillDate());
        verify(subscriptionItemRepository, times(1)).save(any(SubscriptionItem.class));
    }

    @Test
    @DisplayName("Từ chối tạo thuê bao nếu một trong các dịch vụ đã ngừng hoạt động")
    void createSubscription_InactiveService_ThrowsApiException() {
        SubscriptionItemRequest activeItem = new SubscriptionItemRequest();
        activeItem.setServiceId(101L);
        activeItem.setQuantity(1);

        SubscriptionItemRequest inactiveItem = new SubscriptionItemRequest();
        inactiveItem.setServiceId(103L);
        inactiveItem.setQuantity(2);

        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);
        req.setItems(List.of(activeItem, inactiveItem));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));
        when(serviceRepository.findById(101L)).thenReturn(Optional.of(cloudServer));
        when(serviceRepository.findById(103L)).thenReturn(Optional.of(inactiveService));

        ApiException ex = assertThrows(ApiException.class, () -> subscriptionService.createSubscription(req, saleUser));
        assertTrue(ex.getMessage().contains("ngừng hoạt động"));
        verify(subscriptionRepository, never()).save(any());
        verify(subscriptionItemRepository, never()).save(any());
    }

    @Test
    @DisplayName("Từ chối tạo thuê bao nếu không truyền items và không truyền serviceId")
    void createSubscription_NoItems_ThrowsApiException() {
        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));

        ApiException ex = assertThrows(ApiException.class, () -> subscriptionService.createSubscription(req, saleUser));
        assertTrue(ex.getMessage().contains("ít nhất một dịch vụ"));
    }

    @Test
    @DisplayName("Hủy thuê bao cuối cùng đang ACTIVE tự động chuyển khách hàng sang CHURNED")
    void cancelSubscription_LastActiveSub_TriggersAutoChurn() {
        leadCustomer.setStatus(CustomerStatus.ACTIVE);
        SubscriptionItem item = SubscriptionItem.builder()
                .id(1L)
                .service(cloudServer)
                .quantity(2)
                .unitPrice(new BigDecimal("4500000.00"))
                .amount(new BigDecimal("9000000.00"))
                .build();

        Subscription activeSub = Subscription.builder()
                .id(600L)
                .customer(leadCustomer)
                .service(cloudServer)
                .items(List.of(item))
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.MONTHLY)
                .contractedPrice(new BigDecimal("9000000.00"))
                .build();

        when(subscriptionRepository.findById(600L)).thenReturn(Optional.of(activeSub));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));
        when(subscriptionRepository.countByCustomerIdAndStatus(10L, SubscriptionStatus.ACTIVE)).thenReturn(0L);

        Subscription cancelled = subscriptionService.cancelSubscription(600L, saleUser);

        assertEquals(SubscriptionStatus.CANCELLED, cancelled.getStatus());
        assertNotNull(cancelled.getEndDate());
        assertEquals(CustomerStatus.CHURNED, leadCustomer.getStatus());
        verify(customerRepository, times(1)).save(leadCustomer);
        verify(auditLogService, times(1)).logAction(eq("Customer"), eq("10"), eq("AUTO_CHURN"), eq("ACTIVE"), eq("CHURNED"), eq(saleUser));
    }

    @Test
    @DisplayName("Win-back: Khách hàng CHURNED đăng ký thuê bao mới tự động chuyển về ACTIVE")
    void createSubscription_ChurnedCustomer_ReactivatesToActive() {
        leadCustomer.setStatus(CustomerStatus.CHURNED);

        SubscriptionItemRequest item = new SubscriptionItemRequest();
        item.setServiceId(101L);
        item.setQuantity(1);

        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);
        req.setStartDate(LocalDate.of(2026, 12, 7));
        req.setItems(List.of(item));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));
        when(serviceRepository.findById(101L)).thenReturn(Optional.of(cloudServer));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            s.setId(502L);
            return s;
        });
        when(subscriptionItemRepository.save(any(SubscriptionItem.class))).thenAnswer(inv -> inv.getArgument(0));

        Subscription result = subscriptionService.createSubscription(req, saleUser);

        assertEquals(SubscriptionStatus.ACTIVE, result.getStatus());
        assertEquals(CustomerStatus.ACTIVE, leadCustomer.getStatus());
        verify(customerRepository, times(1)).save(leadCustomer);
        verify(auditLogService, times(1)).logAction(eq("Customer"), eq("10"), eq("WIN_BACK"), eq("CHURNED"), eq("ACTIVE"), eq(saleUser));
    }

    @Test
    @DisplayName("Chặn tạo thuê bao mới nếu khách hàng đang bị SUSPENDED")
    void createSubscription_SuspendedCustomer_ThrowsApiException() {
        leadCustomer.setStatus(CustomerStatus.SUSPENDED);

        SubscriptionItemRequest item = new SubscriptionItemRequest();
        item.setServiceId(101L);
        item.setQuantity(1);

        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);
        req.setItems(List.of(item));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));

        ApiException ex = assertThrows(ApiException.class, () -> subscriptionService.createSubscription(req, saleUser));
        assertTrue(ex.getMessage().contains("SUSPENDED"));
        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Chặn tạo thuê bao nếu ngày hết hạn nhỏ hơn ngày bắt đầu")
    void createSubscription_EndDateBeforeStartDate_ThrowsApiException() {
        SubscriptionItemRequest item = new SubscriptionItemRequest();
        item.setServiceId(101L);
        item.setQuantity(1);

        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);
        req.setStartDate(LocalDate.of(2026, 12, 10));
        req.setEndDate(LocalDate.of(2026, 12, 1));
        req.setItems(List.of(item));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));

        ApiException ex = assertThrows(ApiException.class, () -> subscriptionService.createSubscription(req, saleUser));
        assertTrue(ex.getMessage().contains("Ngày hết hạn"));
        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Chặn tạo thuê bao nếu chọn trùng lặp cùng một dịch vụ nhiều dòng")
    void createSubscription_DuplicateServiceInItems_ThrowsApiException() {
        SubscriptionItemRequest row1 = new SubscriptionItemRequest();
        row1.setServiceId(101L);
        row1.setQuantity(1);

        SubscriptionItemRequest row2 = new SubscriptionItemRequest();
        row2.setServiceId(101L);
        row2.setQuantity(2);

        SubscriptionCreateRequest req = new SubscriptionCreateRequest();
        req.setCustomerId(10L);
        req.setBillingCycle(BillingCycle.MONTHLY);
        req.setItems(List.of(row1, row2));

        when(customerRepository.findById(10L)).thenReturn(Optional.of(leadCustomer));
        when(serviceRepository.findById(101L)).thenReturn(Optional.of(cloudServer));

        ApiException ex = assertThrows(ApiException.class, () -> subscriptionService.createSubscription(req, saleUser));
        assertTrue(ex.getMessage().contains("trùng lặp"));
        verify(subscriptionRepository, never()).save(any());
    }
}
