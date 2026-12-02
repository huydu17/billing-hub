package vn.java.b2bsystem.dtomapper;

import org.springframework.beans.BeanUtils;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.dto.response.UserResponse;

import java.util.stream.Collectors;

public class UserDTOMapper {
    public static UserResponse fromUser(User user) {
        UserResponse userDTO = new UserResponse();
        BeanUtils.copyProperties(user, userDTO);
        
        // Map collective role names if roles exist
        if (user.getUserRoles() != null) {
            String roleNames = user.getUserRoles().stream()
                    .map(ur -> ur.getRole().getName())
                    .collect(Collectors.joining(", "));
            userDTO.setRoleName(roleNames);
            
            // Map collective permissions dynamically from roles
            String permissions = user.getUserRoles().stream()
                    .filter(ur -> ur.getRole() != null && ur.getRole().getRolePermissions() != null)
                    .flatMap(ur -> ur.getRole().getRolePermissions().stream())
                    .filter(rp -> rp.getPermission() != null)
                    .map(rp -> rp.getPermission().getName())
                    .distinct()
                    .collect(Collectors.joining(", "));
            userDTO.setPermissions(permissions);
        }
        
        return userDTO;
    }

    public static User toUser(UserResponse userDTO) {
        User user = new User();
        BeanUtils.copyProperties(userDTO, user);
        return user;
    }
}