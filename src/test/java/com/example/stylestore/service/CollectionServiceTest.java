package com.example.stylestore.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CollectionServiceTest {

    @Mock private CollectionRepository collectionRepository;
    @Mock private CollectionProductRepository collectionProductRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductMapper productMapper;

    private CollectionService collectionService;

    @BeforeEach
    void setUp() {
        collectionService = new CollectionService(
            collectionRepository,
            collectionProductRepository,
            productRepository,
            new CollectionMapper(),
            productMapper
        );
    }

    @Test
    void rejectsExpiredCollectionByDateRange() {
        Collection expired = new Collection();
        expired.setId(1L);
        expired.setSlug("summer-sale");
        expired.setActive(true);
        expired.setEndsAt(LocalDateTime.now().minusDays(1));

        when(collectionRepository.findBySlug("summer-sale")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> collectionService.getProductsBySlug("summer-sale", PageRequest.of(0, 12)))
            .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void preventsDuplicateProductInCollection() {
        Collection c = new Collection();
        c.setId(1L);
        Product p = new Product();
        p.setId(10L);

        when(collectionRepository.findById(1L)).thenReturn(Optional.of(c));
        when(productRepository.findById(10L)).thenReturn(Optional.of(p));
        when(collectionProductRepository.existsByCollectionIdAndProductId(1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> collectionService.addProduct(1L, 10L, 1))
            .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void returnsProductsOrderedByPosition() {
        Collection c = new Collection();
        c.setId(1L);
        c.setSlug("featured");
        c.setActive(true);

        Product p1 = new Product();
        p1.setId(101L);
        CollectionProduct cp1 = new CollectionProduct();
        cp1.setCollection(c);
        cp1.setProduct(p1);
        cp1.setPosition(1);

        ProductResponseDto dto1 = mock(ProductResponseDto.class);

        when(collectionRepository.findBySlug("featured")).thenReturn(Optional.of(c));
        when(collectionProductRepository.findByCollectionIdOrderByPositionAscIdAsc(eq(1L), any()))
            .thenReturn(new PageImpl<>(List.of(cp1)));
        when(productMapper.toDto(p1)).thenReturn(dto1);

        Page<ProductResponseDto> result = collectionService.getProductsBySlug("featured", PageRequest.of(0, 12));
        assertThat(result.getContent()).containsExactly(dto1);
    }
}
