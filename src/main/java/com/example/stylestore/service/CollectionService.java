package com.example.stylestore.service;

import com.example.stylestore.dto.CollectionDto;
import com.example.stylestore.dto.CollectionRequest;
import com.example.stylestore.dto.ProductDto;
import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.entity.Collection;
import com.example.stylestore.entity.CollectionProduct;
import com.example.stylestore.entity.Product;
import com.example.stylestore.mapper.CollectionMapper;
import com.example.stylestore.mapper.ProductMapper;
import com.example.stylestore.repository.CollectionProductRepository;
import com.example.stylestore.repository.CollectionRepository;
import com.example.stylestore.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CollectionService {

    private final CollectionRepository collectionRepository;
    private final CollectionProductRepository collectionProductRepository;
    private final ProductRepository productRepository;
    private final CollectionMapper collectionMapper;
    private final ProductMapper productMapper;

    public CollectionService(
            CollectionRepository collectionRepository,
            CollectionProductRepository collectionProductRepository,
            ProductRepository productRepository,
            CollectionMapper collectionMapper,
            ProductMapper productMapper) {
        this.collectionRepository = collectionRepository;
        this.collectionProductRepository = collectionProductRepository;
        this.productRepository = productRepository;
        this.collectionMapper = collectionMapper;
        this.productMapper = productMapper;
    }

    @Cacheable("collections")
    @Transactional(readOnly = true)
    public List<CollectionDto> listVisibleCollections() {
        return collectionRepository.findVisibleCollections(LocalDateTime.now())
                .stream()
                .map(collectionMapper::toDto)
                .toList();
    }

    @Cacheable(value = "collectionProducts", key = "#slug + '-' + #pageable.pageNumber + '-' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public Page<ProductResponseDto> getProductsBySlug(String slug, Pageable pageable) {
        Collection collection = collectionRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));

        LocalDateTime now = LocalDateTime.now();
        boolean visible = collection.isActive()
                && (collection.getStartsAt() == null || !collection.getStartsAt().isAfter(now))
                && (collection.getEndsAt() == null || !collection.getEndsAt().isBefore(now));
        if (!visible) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection is not currently active");
        }

        return collectionProductRepository
                .findByCollectionIdOrderByPositionAscIdAsc(collection.getId(), pageable)
                .map(cp -> productMapper.toDto(cp.getProduct()));
    }

    @CacheEvict(value = {"collections", "collectionProducts"}, allEntries = true)
    @Transactional
    public CollectionDto createCollection(CollectionRequest request) {
        if (collectionRepository.existsBySlug(request.slug())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Collection slug already exists");
        }
        Collection collection = new Collection();
        applyRequest(collection, request);
        return collectionMapper.toDto(collectionRepository.save(collection));
    }

    @CacheEvict(value = {"collections", "collectionProducts"}, allEntries = true)
    @Transactional
    public CollectionDto updateCollection(Long id, CollectionRequest request) {
        Collection collection = collectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        if (!collection.getSlug().equals(request.slug()) && collectionRepository.existsBySlug(request.slug())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Collection slug already exists");
        }
        applyRequest(collection, request);
        return collectionMapper.toDto(collectionRepository.save(collection));
    }

    @CacheEvict(value = {"collections", "collectionProducts"}, allEntries = true)
    @Transactional
    public void addProduct(Long collectionId, Long productId, int position) {
        Collection collection = collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        if (collectionProductRepository.existsByCollectionIdAndProductId(collectionId, productId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product already in collection");
        }
        CollectionProduct cp = new CollectionProduct();
        cp.setCollection(collection);
        cp.setProduct(product);
        cp.setPosition(position);
        collectionProductRepository.save(cp);
    }

    @CacheEvict(value = {"collections", "collectionProducts"}, allEntries = true)
    @Transactional
    public void removeProduct(Long collectionId, Long productId) {
        CollectionProduct cp = collectionProductRepository.findByCollectionIdAndProductId(collectionId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not in collection"));
        collectionProductRepository.delete(cp);
    }

    private void applyRequest(Collection collection, CollectionRequest request) {
        collection.setName(request.name());
        collection.setSlug(request.slug());
        collection.setDescription(request.description());
        collection.setImageUrl(request.imageUrl());
        collection.setActive(request.active() == null || request.active());
        collection.setStartsAt(request.startsAt());
        collection.setEndsAt(request.endsAt());
    }
}
