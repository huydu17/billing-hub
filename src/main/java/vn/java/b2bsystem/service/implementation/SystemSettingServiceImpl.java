package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.dto.request.SystemSettingRequest;
import vn.java.b2bsystem.dto.response.SystemSettingResponse;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.service.SystemSettingService;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SystemSettingServiceImpl implements SystemSettingService {

    private final SystemSettingRepository systemSettingRepository;

    @Override
    public SystemSettingResponse getSettings() {
        SystemSetting setting = getSettingEntity();
        return mapToResponse(setting);
    }

    @Override
    public SystemSetting getSettingEntity() {
        return systemSettingRepository.findFirstByOrderByIdAsc()
                .orElseGet(this::createDefaultSetting);
    }

    @Override
    public SystemSettingResponse updateSettings(SystemSettingRequest form) {
        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc()
                .orElseGet(this::createDefaultSetting);

        setting.setCompanyName(form.getCompanyName());
        setting.setTaxCode(form.getTaxCode());
        setting.setAddress(form.getAddress());
        setting.setPhone(form.getPhone());
        setting.setEmail(form.getEmail());
        setting.setLogoUrl(form.getLogoUrl());
        setting.setDefaultVat(form.getDefaultVat());
        setting.setCurrency(form.getCurrency());
        setting.setBankInfo(form.getBankInfo());
        setting.setBankAccount(form.getBankAccount());
        setting.setBankName(form.getBankName());
        setting.setBillingDay(form.getBillingDay());
        setting.setAutoSendEmail(form.getAutoSendEmail());
        setting.setAutoSuspend(form.getAutoSuspend());
        setting.setUpdatedAt(LocalDateTime.now());

        SystemSetting saved = systemSettingRepository.save(setting);
        log.info("Cập nhật cấu hình hệ thống thành công.");
        return mapToResponse(saved);
    }

    @Override
    public SystemSettingResponse updateLogoUrl(String logoUrl) {
        SystemSetting setting = systemSettingRepository.findFirstByOrderByIdAsc()
                .orElseGet(this::createDefaultSetting);
        setting.setLogoUrl(logoUrl);
        setting.setUpdatedAt(LocalDateTime.now());
        SystemSetting saved = systemSettingRepository.save(setting);
        log.info("Cập nhật Logo công ty thành công: {}", logoUrl);
        return mapToResponse(saved);
    }

    private SystemSetting createDefaultSetting() {
        SystemSetting defaultSetting = SystemSetting.builder()
                .companyName("CÔNG TY TNHH CÔNG NGHỆ VNPT-IT")
                .taxCode("0101234567")
                .address("Tòa nhà VNPT, 57 Huỳnh Thúc Kháng, Đống Đa, Hà Nội")
                .phone("1800 1260")
                .email("support@vnpt.vn")
                .defaultVat("10")
                .currency("VND")
                .bankInfo("Ngân hàng TMCP Ngoại thương (Vietcombank) - STK: 0123456789 - CTK: CÔNG TY TNHH CÔNG NGHỆ VNPT-IT")
                .bankAccount("0123456789")
                .bankName("Ngân hàng TMCP Ngoại thương Việt Nam (Vietcombank)")
                .billingDay(25)
                .autoSendEmail(true)
                .autoSuspend(false)
                .build();
        return systemSettingRepository.save(defaultSetting);
    }

    private SystemSettingResponse mapToResponse(SystemSetting setting) {
        return SystemSettingResponse.builder()
                .id(setting.getId())
                .companyName(setting.getCompanyName())
                .taxCode(setting.getTaxCode())
                .address(setting.getAddress())
                .phone(setting.getPhone())
                .email(setting.getEmail())
                .logoUrl(setting.getLogoUrl())
                .defaultVat(setting.getDefaultVat())
                .currency(setting.getCurrency())
                .bankInfo(setting.getBankInfo())
                .bankAccount(setting.getBankAccount())
                .bankName(setting.getBankName())
                .billingDay(setting.getBillingDay())
                .autoSendEmail(setting.getAutoSendEmail())
                .autoSuspend(setting.getAutoSuspend())
                .updatedAt(setting.getUpdatedAt())
                .build();
    }
}

