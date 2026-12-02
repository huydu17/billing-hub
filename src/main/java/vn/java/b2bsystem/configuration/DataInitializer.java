package vn.java.b2bsystem.configuration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.entity.Permission;
import vn.java.b2bsystem.entity.Role;
import vn.java.b2bsystem.entity.RolePermission;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.entity.UserRole;
import vn.java.b2bsystem.repository.RoleRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.repository.UserRoleRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final vn.java.b2bsystem.repository.PermissionRepository permissionRepository;
    private final vn.java.b2bsystem.repository.RolePermissionRepository rolePermissionRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        initPermissionsAndRoles();
        initDefaultAdmin();
    }

    private void initPermissionsAndRoles() {
        Role sysAdminRole = createRoleIfNotExists("SYSADMIN", "Quản trị viên cấp cao hệ thống");
        Role adminRole = createRoleIfNotExists("ADMIN", "Quản trị viên toàn quyền hệ thống");
        Role saleRole = createRoleIfNotExists("SALE", "Nhân viên kinh doanh");
        Role accountantRole = createRoleIfNotExists("ACCOUNTANT", "Kế toán viên quản lý hóa đơn & thanh toán");
        Role managerRole = createRoleIfNotExists("MANAGER", "Quản lý phòng ban");

        // 1. Tạo 11 Permissions chuẩn
        Permission crmView = createPermissionIfNotExists("crm_view", "CUSTOMER", "READ", "Xem danh sách khách hàng");
        Permission crmCreate = createPermissionIfNotExists("crm_create", "CUSTOMER", "CREATE", "Thêm mới khách hàng");
        Permission crmEdit = createPermissionIfNotExists("crm_edit", "CUSTOMER", "UPDATE", "Cập nhật thông tin khách hàng");
        Permission crmDelete = createPermissionIfNotExists("crm_delete", "CUSTOMER", "DELETE", "Xóa khách hàng");

        Permission srvView = createPermissionIfNotExists("srv_view", "SERVICE", "READ", "Xem danh mục dịch vụ");
        Permission subCreate = createPermissionIfNotExists("sub_create", "SUBSCRIPTION", "CREATE", "Đăng ký thuê bao mới");

        Permission invView = createPermissionIfNotExists("inv_view", "INVOICE", "READ", "Xem danh sách hóa đơn");
        Permission invIssue = createPermissionIfNotExists("inv_issue", "INVOICE", "ISSUE", "Phát hành/Chốt cước hóa đơn");
        Permission invPay = createPermissionIfNotExists("inv_pay", "INVOICE", "PAY", "Xác nhận thanh toán hóa đơn");

        Permission sysAudit = createPermissionIfNotExists("sys_audit", "SYSTEM", "AUDIT", "Xem Nhật ký hoạt động");
        Permission sysSettings = createPermissionIfNotExists("sys_settings", "SYSTEM", "CONFIG", "Thay đổi cấu hình hệ thống");

        // 2. Gán quyền mặc định nếu Role chưa có bất kỳ quyền nào
        assignPermissionsIfEmpty(sysAdminRole, java.util.List.of(
                crmView, crmCreate, crmEdit, crmDelete,
                srvView, subCreate,
                invView, invIssue, invPay,
                sysAudit, sysSettings
        ));

        assignPermissionsIfEmpty(adminRole, java.util.List.of(
                crmView, crmCreate, crmEdit, crmDelete,
                srvView, subCreate,
                invView, invIssue, invPay,
                sysAudit, sysSettings
        ));

        assignPermissionsIfEmpty(saleRole, java.util.List.of(
                crmView, crmCreate, crmEdit,
                srvView, subCreate,
                invView
        ));

        assignPermissionsIfEmpty(accountantRole, java.util.List.of(
                crmView,
                srvView,
                invView, invIssue, invPay
        ));

        assignPermissionsIfEmpty(managerRole, java.util.List.of(
                crmView, crmCreate, crmEdit,
                srvView, subCreate,
                invView, invIssue, invPay,
                sysAudit
        ));
    }

    private Permission createPermissionIfNotExists(String name, String resource, String action, String description) {
        return permissionRepository.findByName(name).orElseGet(() -> {
            Permission permission = Permission.builder()
                    .name(name)
                    .resource(resource)
                    .action(action)
                    .description(description)
                    .build();
            return permissionRepository.save(permission);
        });
    }

    private void assignPermissionsIfEmpty(Role role, java.util.List<Permission> permissions) {
        if (rolePermissionRepository.findByRoleId(role.getId()).isEmpty()) {
            permissions.forEach(p -> {
                RolePermission rp = RolePermission.builder()
                        .role(role)
                        .permission(p)
                        .build();
                rolePermissionRepository.save(rp);
            });
            log.info("Đã gán {} quyền mặc định cho vai trò {}", permissions.size(), role.getName());
        }
    }

    private Role createRoleIfNotExists(String name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> {
            Role role = Role.builder()
                    .name(name)
                    .description(description)
                    .build();
            return roleRepository.save(role);
        });
    }

    private void initDefaultAdmin() {
        String adminEmail = "admin@billinghub.vn";
        if (userRepository.findByEmail(adminEmail).isEmpty()) {
            Role adminRole = createRoleIfNotExists("ADMIN", "Quản trị viên toàn quyền hệ thống");

            User admin = User.builder()
                    .firstName("Quản trị")
                    .lastName("Hệ thống")
                    .email(adminEmail)
                    .password(passwordEncoder.encode("Admin123@"))
                    .phone("0901234567")
                    .title("Super Administrator")
                    .address("Hà Nội, Việt Nam")
                    .enabled(true)
                    .isNotLocked(true)
                    .isUsingMfa(false)
                    .imageUrl("https://cdn-icons-png.flaticon.com/512/149/149071.png")
                    .build();

            User savedAdmin = userRepository.save(admin);

            UserRole userRole = UserRole.builder()
                    .user(savedAdmin)
                    .role(adminRole)
                    .build();
            userRoleRepository.save(userRole);

            log.info("\n" +
                    "================================================================================\n" +
                    "  >>> ĐÃ KHỞI TẠO TÀI KHOẢN ADMIN MẶC ĐỊNH CHO HỆ THỐNG:\n" +
                    "  >>> Email       : {}\n" +
                    "  >>> Mật khẩu    : Admin123@\n" +
                    "  >>> Vai trò     : ADMIN (ROLE_ADMIN)\n" +
                    "  >>> Trạng thái  : Kích hoạt (enabled = true)\n" +
                    "================================================================================\n",
                    adminEmail);
        }
    }
}
