package com.example.stylestore.service;

import com.example.stylestore.dto.CheckoutRequestDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.stream.Collectors;

@Component
public class CheckoutIdempotencyService {

    private static final int MYSQL_DUPLICATE_KEY_ERROR = 1062;
    private static final int MIN_SECRET_BYTES = 32;
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String INSERT_SQL =
            "INSERT INTO checkout_idempotency_keys "
                    + "(scope_key, idempotency_key, request_hash, status, order_id, created_at, updated_at) "
                    + "VALUES (?, ?, ?, 'PROCESSING', NULL, ?, ?)";
    private static final String COMPLETE_SQL =
            "UPDATE checkout_idempotency_keys SET status = 'COMPLETED', order_id = ?, encrypted_guest_token = ?, updated_at = ? "
                    + "WHERE scope_key = ? AND idempotency_key = ?";

    private final DataSource dataSource;
    private final String idempotencySecret;

    public CheckoutIdempotencyService(
            DataSource dataSource,
            @Value("${app.checkout.idempotency-secret:}") String idempotencySecret) {
        this.dataSource = dataSource;
        this.idempotencySecret = idempotencySecret;
    }

    public boolean tryClaim(String scopeKey, String idempotencyKey, String requestHash) {
        Connection conn = DataSourceUtils.getConnection(dataSource);
        Savepoint savepoint = null;
        try {
            savepoint = conn.setSavepoint("sp_checkout_idempotency");
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());
            try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
                ps.setString(1, scopeKey);
                ps.setString(2, idempotencyKey);
                ps.setString(3, requestHash);
                ps.setTimestamp(4, now);
                ps.setTimestamp(5, now);
                ps.executeUpdate();
            }
            conn.releaseSavepoint(savepoint);
            return true;
        } catch (SQLException ex) {
            rollbackToSavepointSafely(conn, savepoint);
            if (isDuplicateKeyError(ex)) {
                return false;
            }
            throw new DataAccessResourceFailureException(
                    "Failed to reserve checkout idempotency key (code=" + ex.getErrorCode() + ")", ex);
        } finally {
            DataSourceUtils.releaseConnection(conn, dataSource);
        }
    }

    public void markCompleted(String scopeKey, String idempotencyKey, Long orderId) {
        markCompleted(scopeKey, idempotencyKey, orderId, null);
    }

    public void markCompleted(String scopeKey, String idempotencyKey, Long orderId, String encryptedGuestToken) {
        Connection conn = DataSourceUtils.getConnection(dataSource);
        try (PreparedStatement ps = conn.prepareStatement(COMPLETE_SQL)) {
            ps.setLong(1, orderId);
            ps.setString(2, encryptedGuestToken);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(4, scopeKey);
            ps.setString(5, idempotencyKey);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException(
                    "Failed to mark checkout idempotency record completed (code=" + ex.getErrorCode() + ")", ex);
        } finally {
            DataSourceUtils.releaseConnection(conn, dataSource);
        }
    }

    public String deriveGuestScope(CheckoutRequestDto req) {
        byte[] secretBytes = requireValidSecret();
        byte[] scopeKeyBytes = hmacSha256(secretBytes, "stylestore-guest-scope-v1".getBytes(StandardCharsets.UTF_8));
        String identity = norm(req.getPhoneNumber()) + "|" + norm(req.getGuestEmail()).toLowerCase();
        byte[] digest = hmacSha256(scopeKeyBytes, identity.getBytes(StandardCharsets.UTF_8));
        return "GUEST:" + HexFormat.of().formatHex(digest);
    }

    public String encryptGuestToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return null;
        }
        try {
            byte[] aesKeyBytes = deriveAesKey();
            byte[] iv = new byte[GCM_IV_BYTES];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKeyBytes, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(rawToken.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt guest access token", e);
        }
    }

    public String decryptGuestToken(String encrypted) {
        if (encrypted == null || encrypted.isBlank()) {
            return null;
        }
        try {
            byte[] combined = Base64.getDecoder().decode(encrypted);
            if (combined.length <= GCM_IV_BYTES) {
                throw new IllegalStateException("Corrupted encrypted guest token");
            }
            byte[] iv = new byte[GCM_IV_BYTES];
            byte[] ciphertext = new byte[combined.length - GCM_IV_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_BYTES);
            System.arraycopy(combined, GCM_IV_BYTES, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(deriveAesKey(), "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plain = cipher.doFinal(ciphertext);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Failed to decrypt guest access token", e);
        }
    }

    private byte[] deriveAesKey() {
        return hmacSha256(requireValidSecret(), "stylestore-guest-token-aes-v1".getBytes(StandardCharsets.UTF_8));
    }

    private byte[] requireValidSecret() {
        if (idempotencySecret == null || idempotencySecret.isBlank()) {
            throw new IllegalStateException("Checkout idempotency secret (app.checkout.idempotency-secret) must be configured");
        }
        byte[] bytes = idempotencySecret.trim().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("Checkout idempotency secret must be at least 32 bytes");
        }
        return bytes;
    }

    private static byte[] hmacSha256(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    public static String computeRequestHash(CheckoutRequestDto req) {
        String itemsCanonical = req.getItems().stream()
                .map(i -> (i.getProductId() != null ? i.getProductId() : 0L)
                        + ":" + norm(i.getSize()).toUpperCase()
                        + ":" + norm(i.getColor()).toUpperCase()
                        + ":" + i.getQuantity())
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.joining("|"));

        String canonical = String.join("\n",
                norm(req.getCustomerName()),
                norm(req.getPhoneNumber()),
                norm(req.getDeliveryAddress()),
                norm(req.getCouponCode()).toUpperCase(),
                norm(req.getGuestEmail()).toLowerCase(),
                itemsCanonical
        );

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean isDuplicateKeyError(SQLException ex) {
        SQLException current = ex;
        while (current != null) {
            if (current.getErrorCode() == MYSQL_DUPLICATE_KEY_ERROR) {
                return true;
            }
            current = current.getNextException();
        }
        return false;
    }

    private static void rollbackToSavepointSafely(Connection conn, Savepoint savepoint) {
        if (savepoint == null) return;
        try {
            conn.rollback(savepoint);
            conn.releaseSavepoint(savepoint);
        } catch (SQLException ignored) {
        }
    }
}
