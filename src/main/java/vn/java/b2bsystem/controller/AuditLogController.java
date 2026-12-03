package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.dto.response.AuditLogResponse;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dtomapper.AuditDTOMapper;
import vn.java.b2bsystem.service.AuditLogService;

import java.util.List;
import java.util.stream.Collectors;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER') or hasAuthority('AUDIT:SYSTEM')")
@Tag(name = "8. System Audit & Compliance", description = "Nhật ký kiểm toán dữ liệu và theo dõi tuân thủ hệ thống")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<HttpResponse> getAuditLogs(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "15") int size) {
        Page<AuditLogResponse> auditLogsPage = auditLogService.getAuditLogs(page, size)
                .map(AuditDTOMapper::fromAuditLog);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", auditLogsPage))
                        .message("Lấy nhật ký kiểm toán hệ thống thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/entity")
    public ResponseEntity<HttpResponse> getAuditLogsByEntity(
            @RequestParam("entityName") String entityName,
            @RequestParam("entityId") String entityId) {
        List<AuditLogResponse> auditLogs = auditLogService.getAuditLogsByEntity(entityName, entityId).stream()
                .map(AuditDTOMapper::fromAuditLog)
                .collect(Collectors.toList());
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("auditLogs", auditLogs))
                        .message("Lấy nhật ký kiểm toán của đối tượng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }
}
