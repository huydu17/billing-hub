package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.dto.request.SystemSettingRequest;
import vn.java.b2bsystem.dto.response.SystemSettingResponse;
import vn.java.b2bsystem.entity.SystemSetting;
import vn.java.b2bsystem.repository.SystemSettingRepository;
import vn.java.b2bsystem.service.implementation.SystemSettingServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SystemSettingServiceTest {

    @Mock
    private SystemSettingRepository systemSettingRepository;

    @InjectMocks
    private SystemSettingServiceImpl systemSettingService;

    private SystemSetting defaultSetting;

    @BeforeEach
    void setUp() {
        defaultSetting = SystemSetting.builder()
                .id(1L)
                .companyName("VNPT-IT Test")
                .taxCode("0101234567")
                .address("Hà Nội")
                .phone("18001260")
                .email("test@vnpt.vn")
                .bankAccount("0123456789")
                .bankName("Vietcombank")
                .defaultVat("10")
                .currency("VND")
                .billingDay(25)
                .autoSendEmail(true)
                .autoSuspend(false)
                .build();
    }

    @Test
    @DisplayName("Lấy cấu hình hệ thống khi đã tồn tại trong DB")
    void testGetSettings_Existing() {
        when(systemSettingRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(defaultSetting));

        SystemSettingResponse response = systemSettingService.getSettings();

        assertNotNull(response);
        assertEquals("VNPT-IT Test", response.getCompanyName());
        assertEquals("0123456789", response.getBankAccount());
        verify(systemSettingRepository, times(1)).findFirstByOrderByIdAsc();
    }

    @Test
    @DisplayName("Lấy cấu hình hệ thống khi chưa có -> tự động tạo cấu hình mặc định")
    void testGetSettings_DefaultFallback() {
        when(systemSettingRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(systemSettingRepository.save(any(SystemSetting.class))).thenReturn(defaultSetting);

        SystemSettingResponse response = systemSettingService.getSettings();

        assertNotNull(response);
        verify(systemSettingRepository, times(1)).save(any(SystemSetting.class));
    }

    @Test
    @DisplayName("Cập nhật cấu hình hệ thống thành công")
    void testUpdateSettings_Success() {
        when(systemSettingRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(defaultSetting));
        when(systemSettingRepository.save(any(SystemSetting.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SystemSettingRequest updateForm = new SystemSettingRequest();
        updateForm.setCompanyName("Tập đoàn VNPT Mới");
        updateForm.setTaxCode("9999999999");
        updateForm.setBankAccount("9876543210");
        updateForm.setBankName("BIDV");
        updateForm.setBillingDay(28);

        SystemSettingResponse response = systemSettingService.updateSettings(updateForm);

        assertNotNull(response);
        assertEquals("Tập đoàn VNPT Mới", response.getCompanyName());
        assertEquals("9876543210", response.getBankAccount());
        assertEquals("BIDV", response.getBankName());
        verify(systemSettingRepository, times(1)).save(any(SystemSetting.class));
    }
}

