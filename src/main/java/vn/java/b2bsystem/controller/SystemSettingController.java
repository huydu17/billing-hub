package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.java.b2bsystem.dto.request.SystemSettingRequest;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dto.response.SystemSettingResponse;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.service.AuditLogService;
import vn.java.b2bsystem.service.S3StorageService;
import vn.java.b2bsystem.service.SystemSettingService;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/settings")
@RequiredArgsConstructor
@Tag(name = "9. System Settings", description = "Quản lý Cấu hình Doanh nghiệp, Tham số Tài chính & Chốt cước")
public class SystemSettingController {

    private final SystemSettingService systemSettingService;
    private final S3StorageService s3StorageService;
    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Lấy cấu hình hệ thống hiện tại")
    public ResponseEntity<HttpResponse> getSettings() {
        SystemSettingResponse settings = systemSettingService.getSettings();
        return ResponseEntity.ok(
                HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("settings", settings))
                        .message("Lấy cấu hình hệ thống thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build()
        );
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN') or hasAuthority('CONFIG:SYSTEM')")
    @Operation(summary = "Cập nhật cấu hình hệ thống")
    public ResponseEntity<HttpResponse> updateSettings(@RequestBody @Valid SystemSettingRequest form) {
        SystemSettingResponse updatedSettings = systemSettingService.updateSettings(form);
        return ResponseEntity.ok(
                HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("settings", updatedSettings))
                        .message("Cập nhật cấu hình hệ thống thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build()
        );
    }

    @PostMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN') or hasAuthority('CONFIG:SYSTEM')")
    @Operation(summary = "Upload Logo công ty lên AWS S3")
    public ResponseEntity<HttpResponse> uploadCompanyLogo(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        String logoUrl = s3StorageService.uploadImage(file, "logos");
        SystemSettingResponse updatedSettings = systemSettingService.updateLogoUrl(logoUrl);
        User actor = authentication != null && authentication.getPrincipal() instanceof User
                ? (User) authentication.getPrincipal()
                : null;
        auditLogService.logAction("SystemSetting", "1", "UPDATE_LOGO", null, logoUrl, actor);
        return ResponseEntity.ok(
                HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("settings", updatedSettings, "logoUrl", logoUrl))
                        .message("Cập nhật Logo công ty thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build()
        );
    }
}

