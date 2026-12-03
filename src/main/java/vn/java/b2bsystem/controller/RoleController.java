package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.java.b2bsystem.dto.response.ResponseData;
import vn.java.b2bsystem.dto.response.RoleResponse;
import vn.java.b2bsystem.dtomapper.RoleDTOMapper;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "7. Dynamic RBAC Matrix", description = "Quản lý vai trò và ma trận phân quyền động 4 Roles x 11 Permissions")
public class RoleController {

    private final vn.java.b2bsystem.service.RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER')")
    public ResponseEntity<ResponseData<List<RoleResponse>>> getRoles() {
        List<RoleResponse> roles = roleService.getRoles().stream()
                .map(RoleDTOMapper::fromRole)
                .collect(Collectors.toList());
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Lấy danh sách vai trò thành công",
                roles
        ));
    }

    @GetMapping("/permissions-matrix")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN')")
    public ResponseEntity<ResponseData<vn.java.b2bsystem.dto.response.PermissionMatrixResponse>> getPermissionMatrix() {
        vn.java.b2bsystem.dto.response.PermissionMatrixResponse matrix = roleService.getPermissionMatrix();
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Lấy ma trận phân quyền thành công",
                matrix
        ));
    }

    @PutMapping("/permissions-matrix")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN')")
    public ResponseEntity<ResponseData<Void>> updatePermissionMatrix(@RequestBody @jakarta.validation.Valid vn.java.b2bsystem.dto.request.UpdatePermissionMatrixRequest request) {
        roleService.updatePermissionMatrix(request);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Cập nhật ma trận phân quyền thành công",
                null
        ));
    }
}
