package com.iatechnology.platform.security;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Protection of the CIN (national ID number), a sensitive personal data (cahier des charges F3/§18):
 *  - encrypt()/decrypt(): AES-256-GCM, random IV, used by the JPA converter ("chiffré au repos");
 *  - hash(): HMAC-SHA256, deterministic, used for the uniqueness constraint and for look-ups without
 *    ever storing the clear value.
 * The key comes from the configuration property app.crypto.key (see application.yml).
 */
public final class CinCrypto {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static volatile SecretKeySpec aesKey;
    private static volatile SecretKeySpec macKey;

    private CinCrypto() {}

    public static void init(String passphrase) {
        if (passphrase == null || passphrase.length() < 16) {
            throw new IllegalStateException("app.crypto.key must be at least 16 characters long");
        }
        aesKey = new SecretKeySpec(sha256("enc:" + passphrase), "AES");
        macKey = new SecretKeySpec(sha256("mac:" + passphrase), "HmacSHA256");
    }

    /** CIN as typed: spaces removed. Returns null for null/blank. */
    public static String normalize(String cin) {
        if (cin == null) return null;
        String t = cin.replaceAll("\\s+", "");
        return t.isEmpty() ? null : t;
    }

    public static String encrypt(String plain) {
        String value = normalize(plain);
        if (value == null) return null;
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, requireAes(), new GCMParameterSpec(128, iv));
            byte[] ct = c.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(ct, 0, out, iv.length, ct.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException("CIN encryption failed", e);
        }
    }

    /** Returns null when the stored value cannot be decrypted (e.g. the key was changed). */
    public static String decrypt(String stored) {
        if (stored == null || stored.isBlank()) return null;
        try {
            byte[] in = Base64.getDecoder().decode(stored);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, requireAes(), new GCMParameterSpec(128, in, 0, 12));
            return new String(c.doFinal(in, 12, in.length - 12), StandardCharsets.UTF_8);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            return null;
        }
    }

    public static String hash(String cin) {
        String value = normalize(cin);
        if (value == null) return null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(requireMac());
            byte[] d = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("CIN hashing failed", e);
        }
    }

    private static SecretKeySpec requireAes() {
        SecretKeySpec k = aesKey;
        if (k == null) throw new IllegalStateException("CinCrypto not initialised (app.crypto.key)");
        return k;
    }

    private static SecretKeySpec requireMac() {
        SecretKeySpec k = macKey;
        if (k == null) throw new IllegalStateException("CinCrypto not initialised (app.crypto.key)");
        return k;
    }

    private static byte[] sha256(String s) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
