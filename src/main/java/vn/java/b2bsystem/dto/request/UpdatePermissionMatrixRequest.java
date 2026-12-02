package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePermissionMatrixRequest {

    @NotNull(message = "Dữ liệu ma trận phân quyền không được để trống")
    private Map<String, Map<String, Boolean>> rolePermissions;
}
