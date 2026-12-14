package vn.java.b2bsystem.service.implementation;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import vn.java.b2bsystem.service.SmsService;

@Service
@RequiredArgsConstructor
@Slf4j
public class SmsServiceImpl implements SmsService {

    private final Environment environment;

    @Value("${twilio.enabled:false}")
    private boolean twilioEnabled;

    @Value("${twilio.sid-key:}")
    private String sidKey;

    @Value("${twilio.token-key:}")
    private String tokenKey;

    @Value("${twilio.from-number:}")
    private String fromNumber;

    private boolean twilioInitialized = false;

    @PostConstruct
    public void initTwilio() {
        if (!twilioEnabled) {
            log.info("Twilio SMS đang tắt (TWILIO_ENABLED=false).");
            return;
        }
        if (isValidConfig()) {
            Twilio.init(sidKey.trim(), tokenKey.trim());
            twilioInitialized = true;
            log.info("Đã khởi tạo Twilio SMS thành công (from: {}).", fromNumber.trim());
        } else {
            log.warn("TWILIO_ENABLED=true nhưng thiếu TWILIO_SID, TWILIO_TOKEN hoặc TWILIO_FROM.");
        }
    }

    @Override
    @Async
    public void sendVerificationCode(String phone, String code) {
        String messageBody = "BillingHub - Ma xac thuc OTP cua ban la: " + code + ". Ma co hieu luc trong 5 phut.";

        if (twilioEnabled && phone != null && !phone.isBlank() && isValidConfig()) {
            try {
                if (!twilioInitialized) {
                    Twilio.init(sidKey.trim(), tokenKey.trim());
                    twilioInitialized = true;
                }
                String normalizedPhone = normalizeToE164(phone);
                Message message = Message.creator(
                        new PhoneNumber(normalizedPhone),
                        new PhoneNumber(fromNumber.trim()),
                        messageBody
                ).create();
                log.info("Đã gửi SMS OTP thành công tới {} (SID: {})", normalizedPhone, message.getSid());
                return;
            } catch (Exception exception) {
                log.warn("Không thể gửi tin nhắn qua Twilio tới {}: {}", phone, exception.getMessage());
            }
        }

        if (environment.acceptsProfiles(Profiles.of("dev"))) {
            printDevConsoleLog(phone, code);
        } else {
            log.warn("Twilio chưa được cấu hình hoặc gửi thất bại; không in OTP ra log ở môi trường non-dev.");
        }
    }

    private boolean isValidConfig() {
        return sidKey != null && !sidKey.isBlank() && !sidKey.contains("<")
                && tokenKey != null && !tokenKey.isBlank() && !tokenKey.contains("<")
                && fromNumber != null && !fromNumber.isBlank();
    }

    private String normalizeToE164(String rawPhone) {
        String cleaned = rawPhone.replaceAll("[^0-9+]", "");
        if (cleaned.startsWith("+")) {
            return cleaned;
        }
        if (cleaned.startsWith("0")) {
            return "+84" + cleaned.substring(1);
        }
        if (cleaned.startsWith("84") && cleaned.length() >= 11) {
            return "+84" + cleaned.substring(2);
        }
        return "+84" + cleaned;
    }

    private void printDevConsoleLog(String phone, String code) {
        log.info("\n" +
                "========================= [DEV CONSOLE: SMS OTP] =========================\n" +
                "  Gửi tới SĐT    : {}\n" +
                "  Mã OTP 2FA     : {}\n" +
                "  Thời hạn       : 5 phút\n" +
                "==========================================================================",
                phone != null ? phone : "Chưa cập nhật SĐT", code);
    }
}
