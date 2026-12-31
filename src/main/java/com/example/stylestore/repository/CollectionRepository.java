package com.example.stylestore.repository;

import com.example.stylestore.entity.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CollectionRepository extends JpaRepository<Collection, Long> {

    Optional<Collection> findBySlug(String slug);

    boolean existsBySlug(String slug);

    @Query("""
        SELECT c FROM Collection c
        WHERE c.isActive = true
          AND (c.startsAt IS NULL OR c.startsAt <= :now)
          AND (c.endsAt IS NULL OR c.endsAt >= :now)
        ORDER BY c.createdAt DESC
        """)
    List<Collection> findVisibleCollections(@Param("now") LocalDateTime now);
}
