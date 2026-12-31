package com.example.stylestore.service;

import com.example.stylestore.dto.ProductImageDto;
import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.dto.ProductVariantDto;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductImage;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.mapper.ProductMapper;
import com.example.stylestore.repository.ProductRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final com.example.stylestore.repository.ReviewRepository reviewRepository;
    private final ProductMapper productMapper;

    public ProductService(
            ProductRepository productRepository,
            com.example.stylestore.repository.ReviewRepository reviewRepository,
            ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.productMapper = productMapper;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDto> getActiveProductsPage(Long categoryId, String keyword, Pageable pageable) {
        List<ProductResponseDto> all = getActiveProducts(categoryId, keyword);
        int start = (int) Math.min(pageable.getOffset(), all.size());
        int end = Math.min(start + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(start, end), pageable, all.size());
    }

    @Cacheable(
            value = "products",
            key = "(#categoryId != null ? #categoryId : 'all') + ':' + (#keyword != null ? #keyword.trim().toLowerCase() : '')")
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getActiveProducts(Long categoryId, String keyword) {
        List<Product> products;
        if (categoryId != null || (keyword != null && !keyword.trim().isEmpty())) {
            String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
            products = productRepository.findActiveFiltered(categoryId, trimmedKeyword);
        } else {
            products = productRepository.findByActiveTrue();
        }

        return products.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "productById", key = "#id")
    @Transactional(readOnly = true)
    public ProductResponseDto getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return mapToDto(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDto> getRelatedProducts(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        Long categoryId = product.getCategory() != null ? product.getCategory().getId() : null;
        List<Product> candidates = categoryId != null
                ? productRepository.findActiveFiltered(categoryId, null)
                : productRepository.findByActiveTrue();
        return candidates.stream()
                .filter(p -> !p.getId().equals(id))
                .limit(4)
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public ProductResponseDto mapToDto(Product product) {
        ProductResponseDto dto = productMapper.toDto(product);

        List<ProductVariant> variants = product.getVariants() != null ? product.getVariants() : Collections.emptyList();
        List<ProductVariantDto> variantDtos = variants.stream()
                .map(productMapper::toVariantDto)
                .collect(Collectors.toList());
        dto.setVariants(variantDtos);

        List<String> sizes = variants.stream()
                .map(ProductVariant::getSize)
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .collect(Collectors.toList());
        dto.setAvailableSizes(sizes);

        List<String> colors = variants.stream()
                .map(ProductVariant::getColor)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .collect(Collectors.toList());
        dto.setAvailableColors(colors);

        int totalStock = variants.stream()
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();
        dto.setTotalStock(totalStock);
        dto.setInStock(totalStock > 0);

        List<ProductImage> rawImages = product.getImages() != null ? product.getImages() : Collections.emptyList();
        List<ProductImageDto> imageDtos = rawImages.stream()
                .map(img -> new ProductImageDto(img.getId(), img.getImageUrl(), img.getViewType(), img.getSortOrder()))
                .collect(Collectors.toList());
        dto.setImages(imageDtos);

        List<String> gallery = new java.util.ArrayList<>();
        for (ProductImage img : rawImages) {
            if (img.getImageUrl() != null && !img.getImageUrl().isBlank() && !gallery.contains(img.getImageUrl())) {
                gallery.add(img.getImageUrl());
            }
        }
        if (product.getImageUrl() != null && !product.getImageUrl().isBlank() && !gallery.contains(product.getImageUrl())) {
            gallery.add(0, product.getImageUrl());
        }
        dto.setGalleryImages(gallery);

        if (product.getId() != null && reviewRepository != null) {
            Double avg = reviewRepository.getAverageRatingForProduct(product.getId());
            Long count = reviewRepository.getReviewCountForProduct(product.getId());
            dto.setRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 5.0);
            dto.setReviewCount(count != null ? count : 0L);
        }

        return dto;
    }
}
