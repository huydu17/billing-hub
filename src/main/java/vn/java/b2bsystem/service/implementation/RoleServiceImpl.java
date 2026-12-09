package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.request.UpdatePermissionMatrixRequest;
import vn.java.b2bsystem.dto.response.PermissionMatrixResponse;
import vn.java.b2bsystem.entity.Permission;
import vn.java.b2bsystem.entity.Role;
import vn.java.b2bsystem.entity.RolePermission;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.PermissionRepository;
import vn.java.b2bsystem.repository.RolePermissionRepository;
import vn.java.b2bsystem.repository.RoleRepository;
import vn.java.b2bsystem.service.RoleService;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    @Override
    public List<Role> getRoles() {
        return roleRepository.findAll();
    }

    @Override
    public PermissionMatrixResponse getPermissionMatrix() {
        List<Permission> allPermissions = permissionRepository.findAll();
        Map<String, Permission> permMap = allPermissions.stream()
                .collect(Collectors.toMap(Permission::getName, p -> p));

        List<PermissionMatrixResponse.ModuleGroup> groups = List.of(
                createGroup("Module Khách hàng (CRM)", List.of("crm_view", "crm_create", "crm_edit", "crm_delete"), permMap),
                createGroup("Module Dịch vụ & Thuê bao", List.of("srv_view", "sub_create"), permMap),
                createGroup("Module Tài chính (Billing)", List.of("inv_view", "inv_issue", "inv_pay"), permMap),
                createGroup("Module Hệ thống", List.of("sys_audit", "sys_settings"), permMap)
        );

        List<Role> roles = roleRepository.findAll();
        Map<String, Map<String, Boolean>> rolePermissionsMap = new HashMap<>();

        for (Role role : roles) {
            Map<String, Boolean> permsForRole = new HashMap<>();
            Collection<RolePermission> assigned = rolePermissionRepository.findByRoleId(role.getId());
            Set<String> assignedNames = assigned.stream()
                    .filter(rp -> rp.getPermission() != null)
                    .map(rp -> rp.getPermission().getName())
                    .collect(Collectors.toSet());

            for (Permission p : allPermissions) {
                // Vai trò ADMIN / SYSADMIN luôn sở hữu 100% quyền
                boolean hasPermission = isProtectedAdminRole(role.getName()) || assignedNames.contains(p.getName());
                permsForRole.put(p.getName(), hasPermission);
            }
            rolePermissionsMap.put(role.getName(), permsForRole);
        }

        return PermissionMatrixResponse.builder()
                .groups(groups)
                .rolePermissions(rolePermissionsMap)
                .build();
    }

    @Override
    public void updatePermissionMatrix(UpdatePermissionMatrixRequest request) {
        Map<String, Map<String, Boolean>> matrix = request.getRolePermissions();
        if (matrix == null || matrix.isEmpty()) {
            return;
        }

        Map<String, Permission> allPermissions = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getName, p -> p));

        for (Map.Entry<String, Map<String, Boolean>> entry : matrix.entrySet()) {
            String roleName = entry.getKey().trim().toUpperCase();

            // Bỏ qua ADMIN / SYSADMIN vì luôn có toàn quyền tuyệt đối
            if (isProtectedAdminRole(roleName)) {
                continue;
            }

            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ApiException("Không tìm thấy vai trò: " + roleName));

            // Xóa toàn bộ liên kết quyền cũ của Role này bằng batch delete và flush ngay
            rolePermissionRepository.deleteAllInBatch(rolePermissionRepository.findByRoleId(role.getId()));
            rolePermissionRepository.flush();

            // Lưu các quyền mới được tích chọn (true)
            Map<String, Boolean> perms = entry.getValue();
            if (perms != null) {
                perms.forEach((permName, isEnabled) -> {
                    if (Boolean.TRUE.equals(isEnabled)) {
                        Permission p = allPermissions.get(permName);
                        if (p != null) {
                            RolePermission rp = RolePermission.builder()
                                    .role(role)
                                    .permission(p)
                                    .build();
                            rolePermissionRepository.save(rp);
                        }
                    }
                });
            }
            log.info("Đã cập nhật ma trận quyền cho vai trò: {}", roleName);
        }
    }

    private boolean isProtectedAdminRole(String roleName) {
        return "ADMIN".equalsIgnoreCase(roleName) || "SYSADMIN".equalsIgnoreCase(roleName);
    }

    private PermissionMatrixResponse.ModuleGroup createGroup(String groupName, List<String> permNames, Map<String, Permission> permMap) {
        List<PermissionMatrixResponse.PermissionItem> items = new ArrayList<>();
        for (String name : permNames) {
            Permission p = permMap.get(name);
            if (p != null) {
                items.add(PermissionMatrixResponse.PermissionItem.builder()
                        .id(p.getName())
                        .action(p.getDescription() != null ? p.getDescription() : p.getName())
                        .resource(p.getResource())
                        .description(p.getDescription())
                        .build());
            }
        }
        return PermissionMatrixResponse.ModuleGroup.builder()
                .module(groupName)
                .permissions(items)
                .build();
    }
}
