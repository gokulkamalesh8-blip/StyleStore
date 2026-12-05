package com.example.stylestore.service;

import com.example.stylestore.service.FileValidationService.ValidatedFile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.*;

@DisplayName("FileValidationService unit tests")
class FileValidationServiceTest {

    private final FileValidationService fileValidationService = new FileValidationService();

    private byte[] pngHeaderBytes() {
        return new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
    }

    private byte[] jpegHeaderBytes() {
        return new byte[] {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
                0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
        };
    }

    @Test
    @DisplayName("validateImage — valid PNG passes and sanitizes traversal filename")
    void validateImage_validPng_sanitizesName() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../../evil path/photo 1.png",
                "image/png",
                pngHeaderBytes()
        );

        ValidatedFile validated = fileValidationService.validateImage(file);

        assertThat(validated.contentType()).isEqualTo("image/png");
        assertThat(validated.filename()).isEqualTo("photo_1.png");
        assertThat(validated.bytes()).hasSize(16);
    }

    @Test
    @DisplayName("validateImage — valid JPEG passes")
    void validateImage_validJpeg_passes() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "lookbook.jpg", "image/jpeg", jpegHeaderBytes());

        ValidatedFile validated = fileValidationService.validateImage(file);

        assertThat(validated.filename()).isEqualTo("lookbook.jpg");
    }

    @Test
    @DisplayName("validateImage — empty file throws IllegalArgumentException")
    void validateImage_empty_throws() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> fileValidationService.validateImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
    }

    @Test
    @DisplayName("validateImage — oversized file (>5 MB) throws IllegalArgumentException")
    void validateImage_oversized_throws() {
        byte[] huge = new byte[(int) FileValidationService.MAX_FILE_SIZE_BYTES + 1];
        MockMultipartFile file = new MockMultipartFile("file", "huge.png", "image/png", huge);

        assertThatThrownBy(() -> fileValidationService.validateImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5 MB");
    }

    @Test
    @DisplayName("validateImage — disallowed MIME type throws IllegalArgumentException")
    void validateImage_badMimeType_throws() {
        MockMultipartFile file = new MockMultipartFile("file", "payload.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> fileValidationService.validateImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported");
    }

    @Test
    @DisplayName("validateImage — spoofed magic bytes throws IllegalArgumentException")
    void validateImage_spoofedBytes_throws() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.png", "image/png",
                "NOT_A_REAL_PNG_FILE_CONTENT".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> fileValidationService.validateImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    @DisplayName("validateImage — embedded script payload throws SecurityException")
    void validateImage_embeddedScript_throwsSecurityException() {
        byte[] png = pngHeaderBytes();
        byte[] script = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        byte[] combined = new byte[png.length + script.length];
        System.arraycopy(png, 0, combined, 0, png.length);
        System.arraycopy(script, 0, combined, png.length, script.length);

        MockMultipartFile file = new MockMultipartFile("file", "xss.png", "image/png", combined);

        assertThatThrownBy(() -> fileValidationService.validateImage(file))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("suspicious");
    }
}
