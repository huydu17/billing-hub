package vn.java.b2bsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemSettingResponse {
    private Long id;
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
    private LocalDateTime updatedAt;
}

