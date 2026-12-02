package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CustomerActivityRequest {
    @NotBlank(message = "Hành động tương tác không được để trống")
    private String action;
    private String notes;
}

