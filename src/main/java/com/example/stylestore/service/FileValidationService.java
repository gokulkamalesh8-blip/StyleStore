package com.example.stylestore.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Validates uploaded review and return product photos:
 * - Enforces max file size (5 MB)
 * - Enforces allowed image MIME types and magic-byte signatures (JPEG, PNG, WEBP)
 * - Scans payload for embedded script/executable signatures
 * - Sanitizes filenames against path traversal
 */
@Service
public class FileValidationService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    public ValidatedFile validateImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded image file cannot be empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Image exceeds maximum allowed size of 5 MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Unsupported image format. Only JPEG, PNG, and WEBP are allowed.");
        }

        byte[] bytes = file.getBytes();
        if (!matchesImageMagicBytes(bytes, contentType.toLowerCase())) {
            throw new IllegalArgumentException("File content does not match declared image type.");
        }

        if (containsSuspiciousPayload(bytes)) {
            throw new SecurityException("Upload rejected: suspicious script or executable signature detected.");
        }

        String safeName = sanitizeFilename(file.getOriginalFilename());
        return new ValidatedFile(safeName, contentType.toLowerCase(), bytes);
    }

    private boolean matchesImageMagicBytes(byte[] bytes, String mime) {
        if (bytes.length < 12) return false;
        return switch (mime) {
            case "image/jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "image/png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "image/webp" -> bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }

    private boolean containsSuspiciousPayload(byte[] bytes) {
        // Reject PE/ELF executables
        if (bytes.length >= 2 && bytes[0] == 'M' && bytes[1] == 'Z') return true;
        if (bytes.length >= 4 && bytes[0] == 0x7F && bytes[1] == 'E' && bytes[2] == 'L' && bytes[3] == 'F') return true;

        // Scan first 64 KB as text for embedded HTML/PHP script tags
        int scanLen = Math.min(bytes.length, 65536);
        String sample = new String(bytes, 0, scanLen, StandardCharsets.ISO_8859_1).toLowerCase();
        return sample.contains("<script") || sample.contains("<?php") || sample.contains("javascript:");
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) return "upload.jpg";
        String base = original.replace("\\", "/");
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public record ValidatedFile(String filename, String contentType, byte[] bytes) {}
}
