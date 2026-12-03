package vn.java.b2bsystem.service.implementation;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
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

    @Override
    @Async
    public void sendVerificationCode(String phone, String code) {
        String messageBody = "BillingHub - Ma xac thuc OTP cua ban la: " + code + ". Ma co hieu luc trong 5 phut.";

        if (twilioEnabled && phone != null && !phone.isBlank() && !sidKey.isBlank() && !sidKey.contains("<")) {
            try {
                Twilio.init(sidKey, tokenKey);
                PhoneNumber to = phone.startsWith("+") ? new PhoneNumber(phone) : new PhoneNumber("+84" + (phone.startsWith("0") ? phone.substring(1) : phone));
                Message message = Message.creator(to, new PhoneNumber(fromNumber), messageBody).create();
                log.info("SMS OTP sent to {} (SID: {})", phone, message.getSid());
                return;
            } catch (Exception exception) {
                log.warn("Không thể gửi tin nhắn qua Twilio: {}", exception.getMessage());
            }
        }

        if (!twilioEnabled && environment.acceptsProfiles(Profiles.of("dev"))) {
            printDevConsoleLog(phone, code);
        } else {
            log.warn("Twilio chưa được cấu hình hoặc gửi thất bại; không in OTP ra log ở môi trường non-dev.");
        }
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
