package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
public class AuditLogResponse {
    private Long id;
    private String entityName;
    private String entityId;
    private String action;
    private String oldValue;
    private String newValue;
    private UserSummaryResponse changedBy;
    private LocalDateTime changedAt;
}
