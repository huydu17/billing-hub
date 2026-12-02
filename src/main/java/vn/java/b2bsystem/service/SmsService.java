package vn.java.b2bsystem.service;

public interface SmsService {
    void sendVerificationCode(String phone, String code);
}
