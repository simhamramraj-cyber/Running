package com.roaster;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordUtil {

    private static final String HASH_PREFIX = "PBKDF2";

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private static final int ITERATIONS = 120_000;

    private static final int SALT_BYTES = 16;

    private static final int HASH_BITS = 256;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    public static String hashPassword(String password) {

        String cleanPassword = normalizePlainPassword(password);

        if (cleanPassword.isBlank()) {
            throw new IllegalArgumentException("Password cannot be blank.");
        }

        byte[] salt = new byte[SALT_BYTES];

        SECURE_RANDOM.nextBytes(salt);

        byte[] hash = pbkdf2(cleanPassword.toCharArray(), salt, ITERATIONS, HASH_BITS);

        return HASH_PREFIX
                + "$"
                + ITERATIONS
                + "$"
                + Base64.getEncoder().encodeToString(salt)
                + "$"
                + Base64.getEncoder().encodeToString(hash);

    }

    public static boolean verifyPassword(String password, String storedPassword) {

        String cleanPassword = normalizePlainPassword(password);

        String cleanStoredPassword = normalizeStoredPassword(storedPassword);

        if (cleanPassword.isBlank() || cleanStoredPassword.isBlank()) {
            return false;
        }

        if (!isHashedPassword(cleanStoredPassword)) {

            return MessageDigest.isEqual(cleanPassword.getBytes(StandardCharsets.UTF_8), cleanStoredPassword.getBytes(StandardCharsets.UTF_8));

        }

        try {

            String[] parts = cleanStoredPassword.split("\\$");

            if (parts.length != 4) {
                return false;
            }

            int iterations = Integer.parseInt(parts[1]);

            byte[] salt = Base64.getDecoder().decode(parts[2]);

            byte[] expectedHash = Base64.getDecoder().decode(parts[3]);

            byte[] actualHash = pbkdf2(cleanPassword.toCharArray(), salt, iterations, expectedHash.length * 8);

            return MessageDigest.isEqual(expectedHash, actualHash);

        } catch (Exception exception) {

            return false;

        }

    }

    public static boolean isHashedPassword(String storedPassword) {

        String cleanStoredPassword = normalizeStoredPassword(storedPassword);

        return cleanStoredPassword.startsWith(HASH_PREFIX + "$");

    }

    private static String normalizePlainPassword(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\uFEFF", "")
                .replace("\u00A0", " ")
                .strip();

    }

    private static String normalizeStoredPassword(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\uFEFF", "")
                .replace("\u00A0", " ")
                .strip();

    }

    private static byte[] pbkdf2(char[] passwordChars, byte[] salt, int iterations, int keyLengthBits) {

        PBEKeySpec spec = new PBEKeySpec(passwordChars, salt, iterations, keyLengthBits);

        try {

            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);

            return factory
                    .generateSecret(spec)
                    .getEncoded();

        } catch (Exception exception) {

            throw new IllegalStateException("Failed to hash password securely.", exception);

        } finally {

            spec.clearPassword();

        }

    }

}