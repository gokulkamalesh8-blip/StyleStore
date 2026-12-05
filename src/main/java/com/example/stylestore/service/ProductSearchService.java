package com.example.stylestore.service;

import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.dto.ProductSearchDto.*;
import com.example.stylestore.entity.Product;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ReviewRepository;
import com.example.stylestore.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ProductSearchService {

    private final ProductRepository productRepository;
    private final ProductService productService;
    private final ReviewRepository reviewRepository;
    private final WishlistRepository wishlistRepository;

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    public ProductSearchService(
            ProductRepository productRepository,
            ProductService productService,
            ReviewRepository reviewRepository,
            WishlistRepository wishlistRepository) {
        this.productRepository = productRepository;
        this.productService = productService;
        this.reviewRepository = reviewRepository;
        this.wishlistRepository = wishlistRepository;
    }

    @Transactional(readOnly = true)
    public SearchResultPage search(
            String q,
            Long categoryId,
            String category,
            List<String> brands,
            List<String> sizes,
            List<String> colours,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Double minRating,
            Boolean inStock,
            String sort,
            int page,
            int pageSize) {

        List<Product> allProducts = productRepository.findByActiveTrue();
        List<ProductResponseDto> allDtos = allProducts.stream()
                .map(productService::mapToDto)
                .collect(Collectors.toList());

        // Normalise inputs
        final List<String> queryWords = tokenize(q);
        final List<String> normBrands = normalizeList(brands);
        final List<String> normSizes = normalizeList(sizes);
        final List<String> normColours = normalizeList(colours);

        // Filter products
        List<ScoredProduct> filtered = new ArrayList<>();

        for (ProductResponseDto p : allDtos) {
            // Category filter
            if (categoryId != null && (p.getCategoryId() == null || !p.getCategoryId().equals(categoryId))) {
                continue;
            }
            if (category != null && !category.isBlank()) {
                String catName = p.getCategoryName() != null ? normalize(p.getCategoryName()) : "";
                if (!catName.contains(normalize(category))) {
                    continue;
                }
            }

            // Price filter
            if (minPrice != null && p.getPrice().compareTo(minPrice) < 0) {
                continue;
            }
            if (maxPrice != null && p.getPrice().compareTo(maxPrice) > 0) {
                continue;
            }

            // In-stock filter
            if (Boolean.TRUE.equals(inStock) && (!p.isInStock() || p.getTotalStock() <= 0)) {
                continue;
            }

            // Rating filter
            if (minRating != null) {
                if (p.getRating() == null || p.getRating() < minRating) {
                    continue;
                }
            }

            // Brand filter (OR within brands)
            if (!normBrands.isEmpty()) {
                String pBrand = p.getBrand() != null ? normalize(p.getBrand()) : "";
                boolean brandMatch = normBrands.stream().anyMatch(b -> pBrand.contains(b) || b.contains(pBrand));
                if (!brandMatch) {
                    continue;
                }
            }

            // Size and Colour checked TOGETHER on an in-stock variant!
            if (!normSizes.isEmpty() || !normColours.isEmpty()) {
                boolean hasMatchingVariant = false;
                if (p.getVariants() != null) {
                    for (var v : p.getVariants()) {
                        int stock = v.getStockQuantity() != null ? v.getStockQuantity() : 0;
                        if (stock <= 0) continue;

                        String vSize = v.getSize() != null ? normalize(v.getSize()) : "";
                        String vColor = v.getColor() != null ? normalize(v.getColor()) : "";

                        boolean sizeMatch = normSizes.isEmpty() || normSizes.stream().anyMatch(s -> s.equalsIgnoreCase(vSize));
                        boolean colorMatch = normColours.isEmpty() || normColours.stream().anyMatch(c -> vColor.contains(c) || c.contains(vColor));

                        if (sizeMatch && colorMatch) {
                            hasMatchingVariant = true;
                            break;
                        }
                    }
                }
                if (!hasMatchingVariant) {
                    continue;
                }
            }

            // Query text search (every word must match somewhere)
            int score = 0;
            if (!queryWords.isEmpty()) {
                String normName = normalize(p.getName());
                String normBrand = p.getBrand() != null ? normalize(p.getBrand()) : "";
                String normCat = p.getCategoryName() != null ? normalize(p.getCategoryName()) : "";
                String normDesc = p.getDescription() != null ? normalize(p.getDescription()) : "";

                boolean allMatch = true;
                for (String w : queryWords) {
                    boolean inName = containsToken(normName, w);
                    boolean inBrand = containsToken(normBrand, w);
                    boolean inCat = containsToken(normCat, w);
                    boolean inDesc = containsToken(normDesc, w);

                    if (!inName && !inBrand && !inCat && !inDesc) {
                        allMatch = false;
                        break;
                    }

                    if (inName) score += 10;
                    if (inBrand) score += 5;
                    if (inCat) score += 4;
                    if (inDesc) score += 1;
                }
                if (!allMatch) {
                    continue;
                }
            }

            filtered.add(new ScoredProduct(p, score));
        }

        // Compute Facets from filtered products (or all matching if no sub-filter)
        SearchFacets facets = computeFacets(filtered.stream().map(sp -> sp.product).collect(Collectors.toList()));

        // Sorting
        sortProducts(filtered, sort, q);

        // Pagination
        int safePage = Math.max(1, page);
        int safePageSize = Math.min(48, Math.max(1, pageSize));
        int total = filtered.size();
        int totalPages = (int) Math.ceil((double) total / safePageSize);

        int fromIndex = (safePage - 1) * safePageSize;
        List<ProductResponseDto> pagedItems = Collections.emptyList();
        if (fromIndex < total) {
            int toIndex = Math.min(fromIndex + safePageSize, total);
            pagedItems = filtered.subList(fromIndex, toIndex).stream()
                    .map(sp -> sp.product)
                    .collect(Collectors.toList());
        }

        return new SearchResultPage(pagedItems, total, safePage, safePageSize, totalPages, facets);
    }

    @Transactional(readOnly = true)
    public SuggestionResult suggest(String q) {
        if (q == null || q.trim().isBlank()) {
            return new SuggestionResult(Collections.emptyList(), Collections.emptyList());
        }

        String normQ = normalize(q.trim());
        List<Product> all = productRepository.findByActiveTrue();

        Set<String> brandSet = new LinkedHashSet<>();
        List<ProductSuggestionItem> prodList = new ArrayList<>();

        for (Product p : all) {
            String b = p.getBrand();
            if (b != null && normalize(b).contains(normQ)) {
                brandSet.add(b);
            }

            String n = normalize(p.getName());
            if (n.contains(normQ) || (b != null && normalize(b).contains(normQ))) {
                if (prodList.size() < 5) {
                    String catName = p.getCategory() != null ? p.getCategory().getName() : null;
                    prodList.add(new ProductSuggestionItem(
                            p.getId(),
                            p.getName(),
                            p.getBrand() != null ? p.getBrand() : "Atelier Noir",
                            catName,
                            p.getPrice(),
                            p.getImageUrl()
                    ));
                }
            }
        }

        List<String> topBrands = brandSet.stream().limit(2).collect(Collectors.toList());
        return new SuggestionResult(topBrands, prodList);
    }

    private void sortProducts(List<ScoredProduct> list, String sort, String q) {
        String effectiveSort = (sort != null && !sort.isBlank()) ? sort.toLowerCase() :
                (q != null && !q.isBlank() ? "relevance" : "featured");

        switch (effectiveSort) {
            case "relevance" -> list.sort((a, b) -> Integer.compare(b.score, a.score));
            case "newest" -> list.sort((a, b) -> Long.compare(b.product.getId(), a.product.getId()));
            case "price_asc" -> list.sort(Comparator.comparing(sp -> sp.product.getPrice()));
            case "price_desc" -> list.sort((a, b) -> b.product.getPrice().compareTo(a.product.getPrice()));
            case "rating" -> list.sort((a, b) -> Double.compare(
                    b.product.getRating() != null ? b.product.getRating() : 0.0,
                    a.product.getRating() != null ? a.product.getRating() : 0.0
            ));
            case "popularity" -> list.sort((a, b) -> Long.compare(
                    b.product.getReviewCount() != null ? b.product.getReviewCount() : 0L,
                    a.product.getReviewCount() != null ? a.product.getReviewCount() : 0L
            ));
            default -> {} // featured / default keeps curated order
        }
    }

    private SearchFacets computeFacets(List<ProductResponseDto> products) {
        Map<String, Long> brandCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Long> sizeCounts = new LinkedHashMap<>();
        Map<String, Long> colourCounts = new LinkedHashMap<>();
        Map<String, Long> catCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        BigDecimal minP = null;
        BigDecimal maxP = null;

        for (ProductResponseDto p : products) {
            if (p.getPrice() != null) {
                if (minP == null || p.getPrice().compareTo(minP) < 0) minP = p.getPrice();
                if (maxP == null || p.getPrice().compareTo(maxP) > 0) maxP = p.getPrice();
            }

            if (p.getBrand() != null && !p.getBrand().isBlank()) {
                brandCounts.merge(p.getBrand(), 1L, Long::sum);
            }
            if (p.getCategoryName() != null && !p.getCategoryName().isBlank()) {
                catCounts.merge(p.getCategoryName(), 1L, Long::sum);
            }

            if (p.getVariants() != null) {
                Set<String> productSizes = new HashSet<>();
                Set<String> productColours = new HashSet<>();
                for (var v : p.getVariants()) {
                    if (v.getStockQuantity() != null && v.getStockQuantity() > 0) {
                        if (v.getSize() != null && !v.getSize().isBlank()) {
                            productSizes.add(v.getSize().trim());
                        }
                        if (v.getColor() != null && !v.getColor().isBlank()) {
                            productColours.add(v.getColor().trim());
                        }
                    }
                }
                productSizes.forEach(s -> sizeCounts.merge(s, 1L, Long::sum));
                productColours.forEach(c -> colourCounts.merge(c, 1L, Long::sum));
            }
        }

        List<FacetValueCount> brandFacets = brandCounts.entrySet().stream()
                .map(e -> new FacetValueCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        List<FacetValueCount> sizeFacets = sizeCounts.entrySet().stream()
                .map(e -> new FacetValueCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        List<FacetValueCount> colourFacets = colourCounts.entrySet().stream()
                .map(e -> new FacetValueCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        List<FacetValueCount> catFacets = catCounts.entrySet().stream()
                .map(e -> new FacetValueCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        PriceRangeFacet priceFacet = new PriceRangeFacet(
                minP != null ? minP : BigDecimal.ZERO,
                maxP != null ? maxP : BigDecimal.valueOf(10000)
        );

        return new SearchFacets(brandFacets, sizeFacets, colourFacets, catFacets, priceFacet);
    }

    private static String normalize(String s) {
        if (s == null) return "";
        String clean = Normalizer.normalize(s, Normalizer.Form.NFD);
        clean = DIACRITICS.matcher(clean).replaceAll("");
        clean = clean.toLowerCase()
                .replace("'", "")
                .replace("’", "")
                .replace("-", " ")
                .replaceAll("\\s+", " ")
                .trim();
        // Plural / singular normalization
        if (clean.equals("mens") || clean.equals("men")) clean = "men";
        if (clean.equals("womens") || clean.equals("women")) clean = "women";
        if (clean.equals("tshirt") || clean.equals("t shirt")) clean = "tshirt";
        return clean;
    }

    private static List<String> tokenize(String q) {
        if (q == null || q.isBlank()) return Collections.emptyList();
        String norm = normalize(q);
        String[] parts = norm.split("\\s+");
        List<String> list = new ArrayList<>();
        for (String p : parts) {
            if (p.endsWith("s") && p.length() > 3 && !p.equals("dress")) {
                p = p.substring(0, p.length() - 1);
            }
            list.add(p);
        }
        return list;
    }

    private static List<String> normalizeList(List<String> list) {
        if (list == null) return Collections.emptyList();
        return list.stream()
                .filter(Objects::nonNull)
                .map(ProductSearchService::normalize)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());
    }

    private static boolean containsToken(String text, String token) {
        return text.contains(token);
    }

    private record ScoredProduct(ProductResponseDto product, int score) {}
}
