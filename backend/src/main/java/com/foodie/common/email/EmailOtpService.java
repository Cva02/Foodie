
package com.foodie.common.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;

@Service
public class EmailOtpService {
    private static final Logger log =
        LoggerFactory.getLogger(EmailOtpService.class);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final String fromEmail;
    private final int expiryMinutes;

    public EmailOtpService(
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder,
            @Value("${foodie.mail.from:}") String fromEmail,
            @Value("${foodie.password-reset.otp-expiry-minutes:5}")
            int expiryMinutes) {

        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.fromEmail = fromEmail;
        this.expiryMinutes = Math.max(1, expiryMinutes);
    }

    public String generateAndSend(String recipient, String portal) {

        if (recipient == null || recipient.isBlank()
                || fromEmail == null || fromEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email service is not configured."
            );
        }

        String otp = String.format(
                "%06d",
                RANDOM.nextInt(1_000_000)
        );

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(recipient.trim());
        message.setSubject("Foodie - Password Reset OTP");
        message.setText(
                "Hello,\n\n"
                + "Your Foodie " + portal + " password reset OTP is: "
                + otp + "\n\n"
                + "This OTP expires in " + expiryMinutes + " minutes.\n"
                + "Do not share this OTP with anyone.\n\n"
                + "If you did not request this password reset, "
                + "please ignore this email.\n\n"
                + "Regards,\nFoodie Team"
        );

        try {
            mailSender.send(message);
	} catch (MailException ex) {
    log.error("Foodie OTP email delivery failed: {}",
            ex.getMessage(), ex);

    throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Unable to send the password reset email. Please try again later."
    );
}

        return passwordEncoder.encode(otp);
    }

    public boolean verify(String otpHash, String submittedOtp) {

        if (otpHash == null || otpHash.isBlank()
                || submittedOtp == null
                || !submittedOtp.matches("^[0-9]{6}$")) {
            return false;
        }

        return passwordEncoder.matches(submittedOtp, otpHash);
    }
}
