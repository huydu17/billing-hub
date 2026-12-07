package vn.java.b2bsystem.service;

import vn.java.b2bsystem.dto.request.SystemSettingRequest;
import vn.java.b2bsystem.dto.response.SystemSettingResponse;
import vn.java.b2bsystem.entity.SystemSetting;

public interface SystemSettingService {
    SystemSettingResponse getSettings();
    SystemSetting getSettingEntity();
    SystemSettingResponse updateSettings(SystemSettingRequest form);
    SystemSettingResponse updateLogoUrl(String logoUrl);
}

