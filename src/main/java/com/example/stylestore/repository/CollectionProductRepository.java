package com.example.stylestore.repository;

import com.example.stylestore.entity.CollectionProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollectionProductRepository extends JpaRepository<CollectionProduct, Long> {

    Page<CollectionProduct> findByCollectionIdOrderByPositionAscIdAsc(Long collectionId, Pageable pageable);

    boolean existsByCollectionIdAndProductId(Long collectionId, Long productId);

    Optional<CollectionProduct> findByCollectionIdAndProductId(Long collectionId, Long productId);
}
