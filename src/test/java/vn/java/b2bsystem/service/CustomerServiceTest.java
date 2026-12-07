package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.InvoiceStatus;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.CustomerActivityRepository;
import vn.java.b2bsystem.repository.CustomerRepository;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.repository.SubscriptionRepository;
import vn.java.b2bsystem.service.implementation.CustomerServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private CustomerActivityRepository customerActivityRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private CustomerServiceImpl customerService;

    private User adminUser;
    private Customer activeCustomer;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L)
                .email("admin@billinghub.vn")
                .firstName("Admin")
                .lastName("System")
                .build();

        activeCustomer = Customer.builder()
                .id(10L)
                .name("Công ty CP Ánh Dương")
                .email("billing@anhduong.vn")
                .type(CustomerType.ENTERPRISE)
                .status(CustomerStatus.ACTIVE)
                .isDeleted(false)
                .build();
    }

    @Test
    @DisplayName("Chặn chuyển khách hàng sang CHURNED nếu vẫn còn thuê bao ACTIVE")
    void updateCustomerStatus_ToChurnedWithActiveSubs_ThrowsApiException() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(activeCustomer));
        when(subscriptionRepository.countByCustomerIdAndStatus(10L, SubscriptionStatus.ACTIVE)).thenReturn(2L);

        ApiException ex = assertThrows(ApiException.class,
                () -> customerService.updateCustomerStatus(10L, CustomerStatus.CHURNED, adminUser));

        assertTrue(ex.getMessage().contains("thuê bao đang hoạt động"));
        verify(customerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Chặn xóa khách hàng nếu còn hóa đơn chưa thanh toán")
    void deleteCustomer_WithUnpaidInvoices_ThrowsApiException() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(activeCustomer));
        when(subscriptionRepository.countByCustomerIdAndStatus(10L, SubscriptionStatus.ACTIVE)).thenReturn(0L);
        when(invoiceRepository.existsByCustomerIdAndStatus(10L, InvoiceStatus.ISSUED)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> customerService.deleteCustomer(10L, adminUser));

        assertTrue(ex.getMessage().contains("hóa đơn chưa thanh toán"));
        verify(customerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Xóa mềm khách hàng hợp lệ sẽ giải phóng email sang deletedEmail")
    void deleteCustomer_Eligible_MovesEmailToDeletedEmail() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(activeCustomer));
        when(subscriptionRepository.countByCustomerIdAndStatus(10L, SubscriptionStatus.ACTIVE)).thenReturn(0L);
        when(invoiceRepository.existsByCustomerIdAndStatus(10L, InvoiceStatus.ISSUED)).thenReturn(false);
        when(invoiceRepository.existsByCustomerIdAndStatus(10L, InvoiceStatus.OVERDUE)).thenReturn(false);

        customerService.deleteCustomer(10L, adminUser);

        assertTrue(activeCustomer.isDeleted());
        assertNull(activeCustomer.getEmail());
        assertEquals("billing@anhduong.vn", activeCustomer.getDeletedEmail());
        verify(customerRepository, times(1)).save(activeCustomer);
    }
}
