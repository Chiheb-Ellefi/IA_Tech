package com.iatechnology.platform.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;

/** Jeton signé (HMAC-SHA256) à durée limitée pour télécharger une version de rapport (RA-24). */
public final class SignedLink {

    public record Claims(long versionId, String format, String email, long expiresAt) {}

    private final byte[] key;

    public SignedLink(String masterSecret) {
        // Clé dérivée : un jeton de lien ne peut pas être confondu avec un jeton de session.
        this.key = hmac(masterSecret.getBytes(StandardCharsets.UTF_8), "report-link".getBytes(StandardCharsets.UTF_8));
    }

    public String sign(Claims c) {
        byte[] payload = (c.versionId() + "\n" + c.format() + "\n" + c.expiresAt() + "\n" + c.email())
                .getBytes(StandardCharsets.UTF_8);
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return encoder.encodeToString(payload) + "." + encoder.encodeToString(hmac(key, payload));
    }

    /** Vide si le jeton est mal formé, modifié ou expiré. {@code now} est en secondes. */
    public Optional<Claims> verify(String token, long now) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 2) {
                return Optional.empty();
            }
            byte[] payload = Base64.getUrlDecoder().decode(parts[0]);
            if (!MessageDigest.isEqual(hmac(key, payload), Base64.getUrlDecoder().decode(parts[1]))) {
                return Optional.empty();
            }
            String[] f = new String(payload, StandardCharsets.UTF_8).split("\n", 4);
            Claims c = new Claims(Long.parseLong(f[0]), f[1], f[3], Long.parseLong(f[2]));
            return now < c.expiresAt() ? Optional.of(c) : Optional.empty();
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            return Optional.empty();
        }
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
