package com.iatechnology.platform.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;

/**
 * Jeton de réinitialisation sans table : signé, limité dans le temps et lié au mot de passe actuel,
 * il cesse donc de fonctionner dès que le mot de passe a changé.
 */
public final class ResetToken {

    private final byte[] key;

    public ResetToken(String masterSecret) {
        this.key = hmac(masterSecret.getBytes(StandardCharsets.UTF_8), "password-reset".getBytes(StandardCharsets.UTF_8));
    }

    /** {@code expiresAt} en secondes. */
    public String create(String email, String currentPasswordHash, long expiresAt) {
        String payload = expiresAt + "\n" + email;
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return encoder.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "."
                + encoder.encodeToString(sign(payload, currentPasswordHash));
    }

    /** E-mail annoncé par le jeton, à vérifier ensuite avec {@link #isValid}. */
    public Optional<String> email(String token) {
        return payload(token).map(p -> p.substring(p.indexOf('\n') + 1));
    }

    public boolean isValid(String token, String currentPasswordHash, long now) {
        Optional<String> payload = payload(token);
        if (payload.isEmpty()) {
            return false;
        }
        try {
            byte[] given = Base64.getUrlDecoder().decode(token.substring(token.indexOf('.') + 1));
            String p = payload.get();
            return MessageDigest.isEqual(sign(p, currentPasswordHash), given)
                    && now < Long.parseLong(p.substring(0, p.indexOf('\n')));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private Optional<String> payload(String token) {
        if (token == null || token.indexOf('.') < 1) {
            return Optional.empty();
        }
        try {
            String p = new String(Base64.getUrlDecoder().decode(token.substring(0, token.indexOf('.'))),
                    StandardCharsets.UTF_8);
            return p.indexOf('\n') > 0 ? Optional.of(p) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private byte[] sign(String payload, String passwordHash) {
        return hmac(key, (payload + "\n" + passwordHash).getBytes(StandardCharsets.UTF_8));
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
