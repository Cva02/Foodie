package com.foodie.customer.config;

import com.foodie.customer.model.User;
import com.foodie.customer.repo.Repos.UserRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@Component
public class TokenService {

    private final byte[] key;
    private final long ttlSeconds;
    private final UserRepo users;

    public TokenService(
            @Value("${foodie.auth.secret}") String secret,
            @Value("${foodie.auth.token-days}") long days,
            UserRepo users) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("AUTH_SECRET is not configured");
        }

        this.key = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = days * 86400;
        this.users = users;
    }

    public String create(long userId) {
        long issuedAt = Instant.now().toEpochMilli();
        long expiry = (issuedAt / 1000) + ttlSeconds;

        String payload = userId + ":" + issuedAt + ":" + expiry;
        String p = b64(payload.getBytes(StandardCharsets.UTF_8));

        return p + "." + b64(hmac(p));
    }

    public Long verify(String token) {
        try {
            if (token == null) return null;

            String[] parts = token.split("\\.");
            if (parts.length != 2) return null;

            byte[] expected = hmac(parts[0]);
            byte[] given = Base64.getUrlDecoder().decode(parts[1]);

            if (!MessageDigest.isEqual(expected, given)) return null;

            String[] payload = new String(
                    Base64.getUrlDecoder().decode(parts[0]),
                    StandardCharsets.UTF_8
            ).split(":");

            if (payload.length != 2 && payload.length != 3) return null;

            long userId = Long.parseLong(payload[0]);
            long expiry = Long.parseLong(payload[payload.length - 1]);

            if (expiry < Instant.now().getEpochSecond()) return null;

            User user = users.findById(userId).orElse(null);
            if (user == null) return null;
            if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) return null;

            if (user.getPasswordChangedAt() != null) {
                if (payload.length != 3) return null;

                long issuedAt = Long.parseLong(payload[1]);

                if (issuedAt < user.getPasswordChangedAt().toEpochMilli()) {
                    return null;
                }
            }

            return userId;

        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String b64(byte[] bytes) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}