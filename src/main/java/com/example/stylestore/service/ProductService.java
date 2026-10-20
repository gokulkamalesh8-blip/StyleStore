package com.example.stylestore.service;

import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.dto.ProductVariantDto;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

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

    @Transactional(readOnly = true)
    public ProductResponseDto getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return mapToDto(product);
    }

    public ProductResponseDto mapToDto(Product product) {
        ProductResponseDto dto = new ProductResponseDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setPrice(product.getPrice());
        dto.setImageUrl(product.getImageUrl());
        dto.setActive(product.isActive());

        if (product.getCategory() != null) {
            dto.setCategoryId(product.getCategory().getId());
            dto.setCategoryName(product.getCategory().getName());
        }

        List<ProductVariant> variants = product.getVariants() != null ? product.getVariants() : Collections.emptyList();
        List<ProductVariantDto> variantDtos = variants.stream()
                .map(v -> new ProductVariantDto(v.getId(), v.getSize(), v.getColor(), v.getSku(), v.getStockQuantity()))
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

        return dto;
    }
}
