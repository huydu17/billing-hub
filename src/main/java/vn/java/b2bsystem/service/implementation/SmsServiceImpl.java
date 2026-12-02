package vn.java.b2bsystem.service.implementation;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import vn.java.b2bsystem.service.SmsService;

@Service
@Slf4j
public class SmsServiceImpl implements SmsService {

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

        if (twilioEnabled && phone != null && !phone.isBlank() && !sidKey.contains("<")) {
            try {
                Twilio.init(sidKey, tokenKey);
                PhoneNumber to = phone.startsWith("+") ? new PhoneNumber(phone) : new PhoneNumber("+84" + (phone.startsWith("0") ? phone.substring(1) : phone));
                Message message = Message.creator(to, new PhoneNumber(fromNumber), messageBody).create();
                log.info("SMS OTP sent to {} (SID: {})", phone, message.getSid());
            } catch (Exception exception) {
                log.warn("Không thể gửi tin nhắn qua Twilio: {}. Chuyển sang in ra Console Log.", exception.getMessage());
            }
        }

        printDevConsoleLog(phone, code);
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
