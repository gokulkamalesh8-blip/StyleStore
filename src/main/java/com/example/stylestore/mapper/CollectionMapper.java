package com.example.stylestore.mapper;

import com.example.stylestore.dto.CollectionDto;
import com.example.stylestore.entity.Collection;
import org.springframework.stereotype.Component;

@Component
public class CollectionMapper {

    public CollectionDto toDto(Collection collection) {
        return new CollectionDto(
            collection.getId(),
            collection.getName(),
            collection.getSlug(),
            collection.getDescription(),
            collection.getImageUrl(),
            collection.isActive(),
            collection.getStartsAt(),
            collection.getEndsAt()
        );
    }
}
