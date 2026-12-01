package com.iatechnology.platform.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Captcha arithmétique sans état : la réponse attendue n'est jamais envoyée, seule sa signature l'est. */
public final class Captcha {

    public record Challenge(String question, String token) {}

    private final byte[] key;
    private final SecureRandom random = new SecureRandom();

    public Captcha(String masterSecret) {
        this.key = hmac(masterSecret.getBytes(StandardCharsets.UTF_8), "captcha".getBytes(StandardCharsets.UTF_8));
    }

    /** {@code expiresAt} en secondes. */
    public Challenge create(long expiresAt) {
        int a = 2 + random.nextInt(9), b = 2 + random.nextInt(9);
        String payload = expiresAt + "." + Long.toHexString(random.nextLong());
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String token = enc.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "."
                + enc.encodeToString(sign(payload, a + b));
        return new Challenge(a + " + " + b + " = ?", token);
    }

    public boolean check(String token, String answer, long now) {
        try {
            int value = Integer.parseInt(answer.trim());
            String[] parts = token.split("\\.", -1);
            if (parts.length != 2) {
                return false;
            }
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            return MessageDigest.isEqual(sign(payload, value), Base64.getUrlDecoder().decode(parts[1]))
                    && now < Long.parseLong(payload.substring(0, payload.indexOf('.')));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private byte[] sign(String payload, int answer) {
        return hmac(key, (payload + "|" + answer).getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] hmac(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
