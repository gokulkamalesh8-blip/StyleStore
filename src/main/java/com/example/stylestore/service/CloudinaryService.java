package com.example.stylestore.service;

import com.example.stylestore.service.FileValidationService.ValidatedFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

/**
 * Image hosting service using Cloudinary's signed Upload API when credentials
 * are configured ({@code CLOUDINARY_CLOUD_NAME}, {@code CLOUDINARY_API_KEY}, {@code CLOUDINARY_API_SECRET}),
 * falling back to sanitized Base64 data URIs for zero-config local development.
 */
@Service
public class CloudinaryService {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryService.class);

    @Value("${app.cloudinary.cloud-name:}")
    private String cloudName;

    @Value("${app.cloudinary.api-key:}")
    private String apiKey;

    @Value("${app.cloudinary.api-secret:}")
    private String apiSecret;

    @Value("${app.cloudinary.folder:stylestore}")
    private String folder;

    private final RestClient restClient = RestClient.create();

    public boolean isConfigured() {
        return cloudName != null && !cloudName.isBlank()
                && apiKey != null && !apiKey.isBlank()
                && apiSecret != null && !apiSecret.isBlank();
    }

    @SuppressWarnings("unchecked")
    public String uploadImage(ValidatedFile validated) {
        if (!isConfigured()) {
            log.debug("Cloudinary credentials not configured; returning inline data URI for {}", validated.filename());
            return "data:" + validated.contentType() + ";base64,"
                    + Base64.getEncoder().encodeToString(validated.bytes());
        }

        long timestamp = Instant.now().getEpochSecond();
        String toSign = "folder=" + folder + "&timestamp=" + timestamp + apiSecret;
        String signature = sha1Hex(toSign);

        ByteArrayResource fileResource = new ByteArrayResource(validated.bytes()) {
            @Override
            public String getFilename() {
                return validated.filename();
            }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);
        body.add("api_key", apiKey);
        body.add("timestamp", String.valueOf(timestamp));
        body.add("folder", folder);
        body.add("signature", signature);

        String url = "https://api.cloudinary.com/v1_1/" + cloudName + "/image/upload";
        Map<String, Object> response = restClient.post()
                .uri(url)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null || !response.containsKey("secure_url")) {
            throw new IllegalStateException("Cloudinary upload did not return a secure_url");
        }
        return String.valueOf(response.get("secure_url"));
    }

    private String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable", e);
        }
    }
}
