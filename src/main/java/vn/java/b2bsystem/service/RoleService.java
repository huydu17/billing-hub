package vn.java.b2bsystem.service;

import vn.java.b2bsystem.dto.request.UpdatePermissionMatrixRequest;
import vn.java.b2bsystem.dto.response.PermissionMatrixResponse;
import vn.java.b2bsystem.entity.Role;

import java.util.List;

public interface RoleService {
    List<Role> getRoles();
    PermissionMatrixResponse getPermissionMatrix();
    void updatePermissionMatrix(UpdatePermissionMatrixRequest request);
}
