package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.RoleResponse;
import vn.java.b2bsystem.entity.Role;

public class RoleDTOMapper {

    public static RoleResponse fromRole(Role role) {
        if (role == null) return null;
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .createdAt(role.getCreatedAt())
                .build();
    }
}
