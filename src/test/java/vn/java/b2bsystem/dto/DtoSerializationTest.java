package vn.java.b2bsystem.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.java.b2bsystem.dto.response.*;
import vn.java.b2bsystem.dtomapper.*;
import vn.java.b2bsystem.entity.*;
import vn.java.b2bsystem.enumeration.BillingCycle;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.enumeration.CustomerType;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DtoSerializationTest {

    private ObjectMapper objectMapper;
    private User userWithCycle;
    private Role roleWithCycle;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        Permission permission = Permission.builder()
                .id(1L)
                .name("crm_view")
                .resource("CUSTOMER")
                .action("READ")
                .build();

        roleWithCycle = Role.builder()
                .id(1L)
                .name("ADMIN")
                .description("Admin")
                .createdAt(LocalDateTime.now())
                .build();

        RolePermission rp = RolePermission.builder()
                .id(1L)
                .role(roleWithCycle)
                .permission(permission)
                .build();
        roleWithCycle.setRolePermissions(List.of(rp));

        userWithCycle = User.builder()
                .id(1L)
                .firstName("Admin")
                .lastName("System")
                .email("admin@billinghub.vn")
                .password("$2a$12$superSecretBcryptHash")
                .enabled(true)
                .isNotLocked(true)
                .build();

        UserRole userRole = UserRole.builder()
                .id(1L)
                .user(userWithCycle)
                .role(roleWithCycle)
                .assignedBy(userWithCycle)
                .build();
        userWithCycle.setUserRoles(List.of(userRole));
    }

    @Test
    void entitiesSerializeWithoutStackOverflowAndWithoutPassword() throws Exception {
        String userJson = objectMapper.writeValueAsString(userWithCycle);
        assertFalse(userJson.contains("password"), "User JSON must never expose password");
        assertFalse(userJson.contains("superSecretBcryptHash"));

        String roleJson = objectMapper.writeValueAsString(roleWithCycle);
        assertTrue(roleJson.contains("ADMIN"));
    }

    @Test
    void responseDtosSerializeCleanlyWithoutLeakingSecrets() throws Exception {
        Customer customer = Customer.builder()
                .id(10L)
                .name("VinaTech")
                .email("contact@vinatech.vn")
                .type(CustomerType.ENTERPRISE)
                .status(CustomerStatus.ACTIVE)
                .isDeleted(false)
                .createdBy(userWithCycle)
                .createdAt(LocalDateTime.now())
                .build();

        Service service = Service.builder()
                .id(20L)
                .name("Cloud Server")
                .price(new BigDecimal("4500000.00"))
                .taxRate(new BigDecimal("10.00"))
                .isActive(true)
                .build();

        Subscription subscription = Subscription.builder()
                .id(30L)
                .customer(customer)
                .service(service)
                .status(SubscriptionStatus.ACTIVE)
                .billingCycle(BillingCycle.MONTHLY)
                .contractedPrice(new BigDecimal("9000000.00"))
                .startDate(LocalDate.now())
                .nextBillDate(LocalDate.now().plusMonths(1))
                .createdBy(userWithCycle)
                .build();

        SubscriptionItem subItem = SubscriptionItem.builder()
                .id(31L)
                .subscription(subscription)
                .service(service)
                .quantity(2)
                .unitPrice(new BigDecimal("4500000.00"))
                .amount(new BigDecimal("9000000.00"))
                .build();
        subscription.setItems(List.of(subItem));

        CustomerActivity activity = CustomerActivity.builder()
                .id(40L)
                .customer(customer)
                .user(userWithCycle)
                .action("CALL")
                .notes("Followed up")
                .createdAt(LocalDateTime.now())
                .build();

        ServicePriceHistory history = ServicePriceHistory.builder()
                .id(50L)
                .service(service)
                .oldPrice(new BigDecimal("4000000.00"))
                .newPrice(new BigDecimal("4500000.00"))
                .oldTaxRate(new BigDecimal("8.00"))
                .newTaxRate(new BigDecimal("10.00"))
                .changedBy(userWithCycle)
                .changedAt(LocalDateTime.now())
                .build();

        SystemAuditLog auditLog = SystemAuditLog.builder()
                .id(60L)
                .entityName("Customer")
                .entityId("10")
                .action("CREATE")
                .changedBy(userWithCycle)
                .changedAt(LocalDateTime.now())
                .build();

        UserEvent userEvent = UserEvent.builder()
                .id(70L)
                .user(userWithCycle)
                .event(Event.builder().id(1L).type("LOGIN_ATTEMPT_SUCCESS").description("OK").build())
                .device("Windows")
                .browser("Chrome")
                .ipAddress("127.0.0.1")
                .createdAt(LocalDateTime.now())
                .build();

        String combined = objectMapper.writeValueAsString(List.of(
                RoleDTOMapper.fromRole(roleWithCycle),
                CustomerDTOMapper.fromCustomer(customer),
                CustomerDTOMapper.fromActivity(activity),
                ServiceDTOMapper.fromService(service),
                ServiceDTOMapper.fromPriceHistory(history),
                SubscriptionDTOMapper.fromSubscription(subscription),
                AuditDTOMapper.fromAuditLog(auditLog),
                AuditDTOMapper.fromUserEvent(userEvent)
        ));

        assertFalse(combined.contains("password"), "DTO JSON must never contain password");
        assertFalse(combined.contains("superSecretBcryptHash"));
        assertTrue(combined.contains("\"isActive\":true"));
        assertTrue(combined.contains("\"isDeleted\":false"));
        assertTrue(combined.contains("\"oldTaxRate\":8.00"));
        assertTrue(combined.contains("\"newTaxRate\":10.00"));
        assertTrue(combined.contains("\"browser\":\"Chrome\""));
        assertTrue(combined.contains("\"itemCount\":1"));
        assertTrue(combined.contains("\"quantity\":2"));
    }
}
