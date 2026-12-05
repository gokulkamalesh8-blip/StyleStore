package com.example.stylestore.controller;

import com.example.stylestore.dto.ProductSearchDto.*;
import com.example.stylestore.service.ProductSearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products/search")
@CrossOrigin(origins = "*")
public class ProductSearchController {

    private final ProductSearchService searchService;

    public ProductSearchController(ProductSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public ResponseEntity<SearchResultPage> search(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "brand", required = false) List<String> brands,
            @RequestParam(value = "size", required = false) List<String> sizes,
            @RequestParam(value = "colour", required = false) List<String> colours,
            @RequestParam(value = "color", required = false) List<String> colors,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "minRating", required = false) Double minRating,
            @RequestParam(value = "inStock", required = false) Boolean inStock,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "24") int pageSize) {

        List<String> combinedColours = colours;
        if (colors != null && !colors.isEmpty()) {
            if (combinedColours == null) combinedColours = colors;
            else combinedColours.addAll(colors);
        }

        SearchResultPage result = searchService.search(
                q, categoryId, category, brands, sizes, combinedColours,
                minPrice, maxPrice, minRating, inStock, sort, page, pageSize
        );
        return ResponseEntity.ok(result);
    }

    @GetMapping("/suggest")
    public ResponseEntity<SuggestionResult> suggest(@RequestParam(value = "q", defaultValue = "") String q) {
        return ResponseEntity.ok(searchService.suggest(q));
    }
}
