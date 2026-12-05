package com.example.stylestore.controller;

import com.example.stylestore.service.CloudinaryService;
import com.example.stylestore.service.FileValidationService;
import com.example.stylestore.service.FileValidationService.ValidatedFile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/uploads")
@PreAuthorize("isAuthenticated()")
public class FileUploadController {

    private final FileValidationService fileValidationService;
    private final CloudinaryService cloudinaryService;

    public FileUploadController(
            FileValidationService fileValidationService,
            CloudinaryService cloudinaryService) {
        this.fileValidationService = fileValidationService;
        this.cloudinaryService = cloudinaryService;
    }

    /**
     * Validates an uploaded review or return photo (type, size <= 5MB, magic bytes, script/executable scan)
     * and uploads to Cloudinary CDN when configured (with inline Base64 fallback for local dev).
     */
    @PostMapping("/image")
    public ResponseEntity<Map<String, Object>> uploadValidatedImage(@RequestParam("file") MultipartFile file)
            throws IOException {
        ValidatedFile validated = fileValidationService.validateImage(file);
        String url = cloudinaryService.uploadImage(validated);
        return ResponseEntity.ok(Map.of(
                "filename", validated.filename(),
                "contentType", validated.contentType(),
                "sizeBytes", validated.bytes().length,
                "storage", cloudinaryService.isConfigured() ? "cloudinary" : "inline",
                "url", url
        ));
    }
}
