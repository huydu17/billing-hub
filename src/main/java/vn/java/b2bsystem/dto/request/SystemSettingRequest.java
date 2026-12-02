package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SystemSettingRequest {
    @NotBlank(message = "Tên công ty không được để trống")
    private String companyName;

    private String taxCode;
    private String address;
    private String phone;
    private String email;
    private String logoUrl;
    private String defaultVat;
    private String currency;
    private String bankInfo;
    private String bankAccount;
    private String bankName;
    private Integer billingDay;
    private Boolean autoSendEmail;
    private Boolean autoSuspend;
}

