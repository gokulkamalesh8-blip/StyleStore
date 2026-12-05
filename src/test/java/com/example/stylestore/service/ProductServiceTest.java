package com.example.stylestore.service;

import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.entity.Category;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.mapper.ProductMapper;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService unit tests")
class ProductServiceTest {

    @Mock ProductRepository productRepository;
    @Mock ReviewRepository reviewRepository;
    @Mock ProductMapper productMapper;

    @InjectMocks ProductService productService;

    private Product activeProduct;
    private ProductResponseDto baseDto;

    @BeforeEach
    void setUp() {
        Category cat = new Category();
        cat.setId(1L);
        cat.setName("Men");

        ProductVariant variant = new ProductVariant();
        variant.setSize("M");
        variant.setColor("Black");
        variant.setStockQuantity(10);

        activeProduct = new Product();
        activeProduct.setId(1L);
        activeProduct.setName("Classic Linen Shirt");
        activeProduct.setBrand("Atelier Noir");
        activeProduct.setPrice(new BigDecimal("3999.00"));
        activeProduct.setActive(true);
        activeProduct.setCategory(cat);
        activeProduct.setVariants(List.of(variant));

        baseDto = new ProductResponseDto();
        baseDto.setId(1L);
        baseDto.setName("Classic Linen Shirt");
        baseDto.setBrand("Atelier Noir");
        baseDto.setCategoryId(1L);
        baseDto.setCategoryName("Men");
    }

    @Test
    @DisplayName("getActiveProducts — no filters returns all active products")
    void getActiveProducts_noFilters_returnsAll() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of(activeProduct));
        when(productMapper.toDto(activeProduct)).thenReturn(baseDto);
        when(reviewRepository.getAverageRatingForProduct(1L)).thenReturn(4.5);
        when(reviewRepository.getReviewCountForProduct(1L)).thenReturn(12L);

        List<ProductResponseDto> result = productService.getActiveProducts(null, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Classic Linen Shirt");
        assertThat(result.get(0).getTotalStock()).isEqualTo(10);
        assertThat(result.get(0).isInStock()).isTrue();
        assertThat(result.get(0).getRating()).isEqualTo(4.5);
        verify(productRepository).findByActiveTrue();
        verify(productRepository, never()).findActiveFiltered(any(), any());
    }

    @Test
    @DisplayName("getActiveProducts — with keyword delegates to findActiveFiltered")
    void getActiveProducts_withKeyword_usesFilteredQuery() {
        when(productRepository.findActiveFiltered(null, "linen")).thenReturn(List.of(activeProduct));
        when(productMapper.toDto(activeProduct)).thenReturn(baseDto);
        when(reviewRepository.getAverageRatingForProduct(1L)).thenReturn(null);
        when(reviewRepository.getReviewCountForProduct(1L)).thenReturn(null);

        List<ProductResponseDto> result = productService.getActiveProducts(null, "linen");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRating()).isEqualTo(5.0); // default when null
        verify(productRepository).findActiveFiltered(null, "linen");
    }

    @Test
    @DisplayName("getActiveProducts — with categoryId delegates to findActiveFiltered")
    void getActiveProducts_withCategoryId_usesFilteredQuery() {
        when(productRepository.findActiveFiltered(1L, null)).thenReturn(List.of(activeProduct));
        when(productMapper.toDto(activeProduct)).thenReturn(baseDto);
        when(reviewRepository.getAverageRatingForProduct(any())).thenReturn(4.0);
        when(reviewRepository.getReviewCountForProduct(any())).thenReturn(5L);

        productService.getActiveProducts(1L, null);

        verify(productRepository).findActiveFiltered(1L, null);
    }

    @Test
    @DisplayName("getActiveProductsPage — returns correct page slice")
    void getActiveProductsPage_returnsSlice() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of(activeProduct));
        when(productMapper.toDto(activeProduct)).thenReturn(baseDto);
        when(reviewRepository.getAverageRatingForProduct(any())).thenReturn(4.0);
        when(reviewRepository.getReviewCountForProduct(any())).thenReturn(2L);

        Pageable pageable = PageRequest.of(0, 12);
        Page<ProductResponseDto> page = productService.getActiveProductsPage(null, null, pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getTotalPages()).isEqualTo(1);
        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("getProductById — found returns DTO")
    void getProductById_found() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(activeProduct));
        when(productMapper.toDto(activeProduct)).thenReturn(baseDto);
        when(reviewRepository.getAverageRatingForProduct(1L)).thenReturn(4.0);
        when(reviewRepository.getReviewCountForProduct(1L)).thenReturn(3L);

        ProductResponseDto result = productService.getProductById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getAvailableSizes()).containsExactly("M");
        assertThat(result.getAvailableColors()).containsExactly("Black");
    }

    @Test
    @DisplayName("getProductById — not found throws ResourceNotFoundException")
    void getProductById_notFound_throws() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("mapToDto — out-of-stock product sets inStock false")
    void mapToDto_outOfStock() {
        activeProduct.getVariants().get(0).setStockQuantity(0);
        when(productMapper.toDto(activeProduct)).thenReturn(baseDto);
        when(reviewRepository.getAverageRatingForProduct(1L)).thenReturn(3.0);
        when(reviewRepository.getReviewCountForProduct(1L)).thenReturn(1L);

        ProductResponseDto dto = productService.mapToDto(activeProduct);

        assertThat(dto.isInStock()).isFalse();
        assertThat(dto.getTotalStock()).isZero();
    }
}
