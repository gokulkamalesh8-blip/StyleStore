package com.example.stylestore.dto;

import java.time.LocalDateTime;

public record CollectionDto(
    Long id,
    String name,
    String slug,
    String description,
    String imageUrl,
    boolean active,
    LocalDateTime startsAt,
    LocalDateTime endsAt
) {}
