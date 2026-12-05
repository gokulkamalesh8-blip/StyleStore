package com.example.stylestore.service;

import com.example.stylestore.dto.CartDtos.*;
import com.example.stylestore.entity.*;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    private static final int MAX_QTY_PER_LINE = 10;
    private static final int MAX_LINES_PER_CART = 50;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.getReferenceById(userId);
            return cartRepository.save(new Cart(user));
        });
    }

    @Transactional(readOnly = true)
    public CartResponseDto getCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId).orElse(null);
        if (cart == null || cart.getItems().isEmpty()) {
            return new CartResponseDto(List.of(), 0, BigDecimal.ZERO, false);
        }
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponseDto addToCart(Long userId, AddToCartRequest req) {
        if (req.productId() == null) {
            throw new IllegalArgumentException("Product ID is required");
        }
        int qty = req.quantity() != null && req.quantity() > 0 ? req.quantity() : 1;
        String size = req.size() != null ? req.size().trim() : "";
        String colour = req.getEffectiveColour() != null ? req.getEffectiveColour().trim() : "";

        Product product = productRepository.findById(req.productId())
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active product not found"));

        // Check variant stock
        ProductVariant variant = findMatchingVariant(product, size, colour);
        int availableStock = variant != null && variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
        if (availableStock <= 0) {
            throw new IllegalArgumentException("Creation is currently sold out in size " + size + " / " + colour);
        }

        Cart cart = getOrCreateCart(userId);
        if (cart.getItems().size() >= MAX_LINES_PER_CART) {
            throw new IllegalArgumentException("Cart cannot contain more than " + MAX_LINES_PER_CART + " distinct lines");
        }

        CartItem item = cartItemRepository.findByCartIdAndProductIdAndSizeAndColour(cart.getId(), product.getId(), size, colour)
                .orElse(null);

        if (item != null) {
            int newQty = item.getQuantity() + qty;
            if (newQty > MAX_QTY_PER_LINE) {
                newQty = MAX_QTY_PER_LINE;
            }
            if (newQty > availableStock) {
                throw new IllegalArgumentException("Only " + availableStock + " left in stock");
            }
            item.setQuantity(newQty);
            cartItemRepository.save(item);
        } else {
            if (qty > MAX_QTY_PER_LINE) {
                qty = MAX_QTY_PER_LINE;
            }
            if (qty > availableStock) {
                throw new IllegalArgumentException("Only " + availableStock + " left in stock");
            }
            CartItem newItem = new CartItem(cart, product, size, colour, qty);
            cart.addItem(newItem);
            cartItemRepository.save(newItem);
        }

        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponseDto updateQuantity(Long userId, Long itemId, int newQty) {
        if (newQty <= 0) {
            return removeItem(userId, itemId);
        }
        if (newQty > MAX_QTY_PER_LINE) {
            newQty = MAX_QTY_PER_LINE;
        }

        CartItem item = cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        Product product = item.getProduct();
        ProductVariant variant = findMatchingVariant(product, item.getSize(), item.getColour());
        int availableStock = variant != null && variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;

        if (newQty > availableStock) {
            throw new IllegalArgumentException("Only " + availableStock + " left in stock");
        }

        item.setQuantity(newQty);
        cartItemRepository.save(item);

        return buildCartResponse(item.getCart());
    }

    @Transactional
    public CartResponseDto removeItem(Long userId, Long itemId) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        Cart cart = item.getCart();
        cart.removeItem(item);
        cartItemRepository.delete(item);

        return buildCartResponse(cart);
    }

    @Transactional
    public void clear(Long userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cartItemRepository.deleteByCartId(cart.getId());
            cart.getItems().clear();
        });
    }

    @Transactional
    public MergeCartResponse mergeCart(Long userId, List<AddToCartRequest> guestItems) {
        Cart cart = getOrCreateCart(userId);
        List<String> notices = new ArrayList<>();

        if (guestItems != null) {
            for (AddToCartRequest r : guestItems) {
                try {
                    Product p = productRepository.findById(r.productId()).filter(Product::isActive).orElse(null);
                    if (p == null) {
                        notices.add("An item from your guest bag is no longer available.");
                        continue;
                    }

                    String size = r.size() != null ? r.size().trim() : "";
                    String colour = r.getEffectiveColour() != null ? r.getEffectiveColour().trim() : "";
                    int qty = r.quantity() != null && r.quantity() > 0 ? r.quantity() : 1;

                    ProductVariant variant = findMatchingVariant(p, size, colour);
                    int stock = variant != null && variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
                    if (stock <= 0) {
                        notices.add(p.getName() + " (" + size + " / " + colour + ") is sold out.");
                        continue;
                    }

                    CartItem item = cartItemRepository.findByCartIdAndProductIdAndSizeAndColour(cart.getId(), p.getId(), size, colour)
                            .orElse(null);

                    if (item != null) {
                        int mergedQty = Math.min(MAX_QTY_PER_LINE, Math.min(stock, item.getQuantity() + qty));
                        if (mergedQty < item.getQuantity() + qty) {
                            notices.add(p.getName() + " quantity limited to " + mergedQty + " based on available stock.");
                        }
                        item.setQuantity(mergedQty);
                        cartItemRepository.save(item);
                    } else {
                        int finalQty = Math.min(MAX_QTY_PER_LINE, Math.min(stock, qty));
                        if (finalQty < qty) {
                            notices.add(p.getName() + " quantity adjusted to " + finalQty + ".");
                        }
                        CartItem newItem = new CartItem(cart, p, size, colour, finalQty);
                        cart.addItem(newItem);
                        cartItemRepository.save(newItem);
                    }
                } catch (Exception e) {
                    notices.add("Could not merge an item: " + e.getMessage());
                }
            }
        }

        return new MergeCartResponse(buildCartResponse(cart), notices);
    }

    private CartResponseDto buildCartResponse(Cart cart) {
        List<CartItemDto> dtoList = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalCount = 0;
        boolean hasIssues = false;

        for (CartItem item : cart.getItems()) {
            Product p = item.getProduct();
            ProductVariant variant = findMatchingVariant(p, item.getSize(), item.getColour());

            int stock = (variant != null && variant.getStockQuantity() != null) ? variant.getStockQuantity() : 0;
            boolean isActive = p.isActive();

            boolean available = true;
            String issue = null;

            if (!isActive || stock <= 0) {
                available = false;
                issue = "Sold out";
                hasIssues = true;
            } else if (stock < item.getQuantity()) {
                available = false;
                issue = "Only " + stock + " left in stock";
                hasIssues = true;
            }

            BigDecimal unitPrice = p.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));

            if (available) {
                subtotal = subtotal.add(lineTotal);
                totalCount += item.getQuantity();
            }

            dtoList.add(new CartItemDto(
                    item.getId(),
                    p.getId(),
                    variant != null ? variant.getId() : null,
                    p.getName(),
                    p.getImageUrl(),
                    item.getSize(),
                    item.getColour(),
                    item.getQuantity(),
                    unitPrice,
                    lineTotal,
                    stock,
                    available,
                    issue
            ));
        }

        return new CartResponseDto(dtoList, totalCount, subtotal, hasIssues);
    }

    private ProductVariant findMatchingVariant(Product p, String size, String colour) {
        if (p.getVariants() == null) return null;
        for (ProductVariant v : p.getVariants()) {
            boolean sizeMatch = size.isBlank() || (v.getSize() != null && v.getSize().equalsIgnoreCase(size));
            boolean colourMatch = colour.isBlank() || (v.getColor() != null && v.getColor().equalsIgnoreCase(colour));
            if (sizeMatch && colourMatch) {
                return v;
            }
        }
        return p.getVariants().isEmpty() ? null : p.getVariants().get(0);
    }
}
