package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.util.List;

public class ProductSearchDto {

    public record FacetValueCount(
            String value,
            long count
    ) {}

    public record PriceRangeFacet(
            BigDecimal min,
            BigDecimal max
    ) {}

    public record SearchFacets(
            List<FacetValueCount> brands,
            List<FacetValueCount> sizes,
            List<FacetValueCount> colours,
            List<FacetValueCount> categories,
            PriceRangeFacet priceRange
    ) {}

    public record SearchResultPage(
            List<ProductResponseDto> items,
            long total,
            int page,
            int pageSize,
            int pages,
            SearchFacets facets
    ) {}

    public record SuggestionResult(
            List<String> brands,
            List<ProductSuggestionItem> products
    ) {}

    public record ProductSuggestionItem(
            Long id,
            String name,
            String brand,
            String category,
            BigDecimal price,
            String imageUrl
    ) {}
}
