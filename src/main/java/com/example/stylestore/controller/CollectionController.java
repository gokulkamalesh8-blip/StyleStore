package com.example.stylestore.controller;

import com.example.stylestore.dto.CollectionDto;
import com.example.stylestore.dto.CollectionRequest;
import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.service.CollectionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping
    public List<CollectionDto> listVisible() {
        return collectionService.listVisibleCollections();
    }

    @GetMapping("/{slug}/products")
    public Page<ProductResponseDto> getProducts(
            @PathVariable String slug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return collectionService.getProductsBySlug(slug, PageRequest.of(page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CollectionDto create(@Valid @RequestBody CollectionRequest request) {
        return collectionService.createCollection(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CollectionDto update(@PathVariable Long id, @Valid @RequestBody CollectionRequest request) {
        return collectionService.updateCollection(id, request);
    }

    @PostMapping("/{id}/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void addProduct(
            @PathVariable Long id,
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int position) {
        collectionService.addProduct(id, productId, position);
    }

    @DeleteMapping("/{id}/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void removeProduct(@PathVariable Long id, @PathVariable Long productId) {
        collectionService.removeProduct(id, productId);
    }
}
