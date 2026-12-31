package com.example.stylestore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CollectionRequest(
    @NotBlank(message = "Collection name is required")
    @Size(max = 150, message = "Name must be at most 150 characters")
    String name,

    @NotBlank(message = "Slug is required")
    @Size(max = 160, message = "Slug must be at most 160 characters")
    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug must be lowercase alphanumeric with hyphens")
    String slug,

    String description,

    @Size(max = 500, message = "Image URL must be at most 500 characters")
    String imageUrl,

    Boolean active,
    LocalDateTime startsAt,
    LocalDateTime endsAt
) {}
