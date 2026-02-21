package com.nexwell.service;

import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

@Service
public class OtpService {

    @Value("${spring.mail.host}")
    private String SMTP_HOST;

    @Value("${spring.mail.port}")
    private String SMTP_PORT;

    @Value("${spring.mail.username}")
    private String EMAIL_FROM;

    @Value("${spring.mail.password}")
    private String EMAIL_PASSWORD;

    // اینجا به جای HashMap، از StringRedisTemplate استفاده می‌کنیم که Spring برای ما آماده کرده
    private final StringRedisTemplate redisTemplate;

    // این تابع (Constructor) به صورت خودکار توسط Spring فراخوانی میشه و redisTemplate رو به ما میده
    public OtpService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void sendOtpToEmail(String toEmail) {
        String otpCode = generateOtp(6);
        System.out.println("Generated OTP for " + toEmail + ": " + otpCode);

        // ذخیره کد در Redis
        // کلید: ایمیل کاربر، مقدار: کد OTP
        // با expireAfterQuery(5, TimeUnit.MINUTES) میگیم که بعد از 5 دقیقه خودش حذف بشه
        redisTemplate.opsForValue().set(toEmail, otpCode, 5, TimeUnit.MINUTES);

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.host", SMTP_HOST);
        props.put("mail.smtp.port", SMTP_PORT);

        Session session = Session.getInstance(props, new javax.mail.Authenticator() {
            protected javax.mail.PasswordAuthentication getPasswordAuthentication() {
                return new javax.mail.PasswordAuthentication(EMAIL_FROM, EMAIL_PASSWORD);
            }
        });

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(EMAIL_FROM));
            message.addRecipient(Message.RecipientType.TO, new InternetAddress(toEmail));
            message.setSubject("Your Nexwell Verification Code");
            String emailContent = "Hello,\n\n" +
                                 "Your One-Time Password (OTP) for account verification is:\n\n" +
                                 "---------------------------------\n" +
                                 "      " + otpCode + "\n" +
                                 "---------------------------------\n\n" +
                                 "This code is valid for 5 minutes. Please do not share it with anyone.\n\n" +
                                 "Best regards,\n" +
                                 "The Nexwell Team";
            message.setText(emailContent);
            Transport.send(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // تابع تأیید کد هم ساده‌تر میشه
    public boolean verifyOtp(String email, String inputCode) {
        // ۱. کد رو از Redis بخون
        String storedCode = redisTemplate.opsForValue().get(email);

        // ۲. اگر کدی وجود نداشت (null بود) یعنی یا پیدا نشد یا منقضی شده
        if (storedCode == null) {
            System.out.println("Verification failed: No OTP found or expired for " + email);
            return false;
        }

        // ۳. اگر کد پیدا شد، ببین درسته یا نه
        if (storedCode.equals(inputCode)) {
            System.out.println("Verification successful for " + email);
            // بعد از تأیید موفق، کد رو از Redis پاک کن تا دوباره استفاده نشه
            redisTemplate.delete(email);
            return true;
        } else {
            System.out.println("Verification failed: Incorrect code for " + email);
            return false;
        }
    }

    private String generateOtp(int length) {
        return RandomStringUtils.randomNumeric(length);
    }
}