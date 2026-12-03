package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.UserSummaryResponse;
import vn.java.b2bsystem.entity.User;

public class UserSummaryDTOMapper {

    public static UserSummaryResponse fromUser(User user) {
        if (user == null) return null;
        return UserSummaryResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .build();
    }
}
