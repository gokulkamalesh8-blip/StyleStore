package com.example.stylestore.service;

import com.example.stylestore.dto.CartDtos.*;
import com.example.stylestore.entity.*;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartService unit tests")
class CartServiceTest {

    @Mock CartRepository cartRepository;
    @Mock CartItemRepository cartItemRepository;
    @Mock ProductRepository productRepository;
    @Mock UserRepository userRepository;

    @InjectMocks CartService cartService;

    private User user;
    private Product product;
    private ProductVariant variant;
    private Cart cart;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Priya Patel");

        variant = new ProductVariant();
        variant.setId(55L);
        variant.setSize("S");
        variant.setColor("Navy");
        variant.setStockQuantity(5);

        product = new Product();
        product.setId(10L);
        product.setName("Silk Kurta");
        product.setPrice(new BigDecimal("5999.00"));
        product.setActive(true);
        product.setVariants(new ArrayList<>(List.of(variant)));

        cart = new Cart(user);
        cart.setId(100L);
        cart.setItems(new ArrayList<>());
    }

    @Test
    @DisplayName("getCart — empty cart returns zero totals")
    void getCart_emptyCart_returnsEmpty() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty());

        CartResponseDto response = cartService.getCart(1L);

        assertThat(response.items()).isEmpty();
        assertThat(response.itemCount()).isZero();
        assertThat(response.subtotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("addToCart — valid request adds item to cart and calculates subtotal")
    void addToCart_validRequest_addsItem() {
        AddToCartRequest req = new AddToCartRequest(10L, "S", "Navy", null, 2);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductIdAndSizeAndColour(100L, 10L, "S", "Navy"))
                .thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(inv -> inv.getArgument(0));

        CartResponseDto response = cartService.addToCart(1L, req);

        assertThat(response.itemCount()).isEqualTo(2);
        assertThat(response.subtotal()).isEqualByComparingTo(new BigDecimal("11998.00"));
        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    @DisplayName("addToCart — out-of-stock throws IllegalArgumentException")
    void addToCart_outOfStock_throws() {
        variant.setStockQuantity(0);
        AddToCartRequest req = new AddToCartRequest(10L, "S", "Navy", null, 1);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> cartService.addToCart(1L, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sold out");
    }

    @Test
    @DisplayName("addToCart — inactive product throws ResourceNotFoundException")
    void addToCart_inactiveProduct_throws() {
        product.setActive(false);
        AddToCartRequest req = new AddToCartRequest(10L, "S", "Navy", null, 1);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> cartService.addToCart(1L, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("addToCart — null productId throws IllegalArgumentException")
    void addToCart_nullProductId_throws() {
        AddToCartRequest req = new AddToCartRequest(null, "S", "Navy", null, 1);

        assertThatThrownBy(() -> cartService.addToCart(1L, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product ID");
    }

    @Test
    @DisplayName("updateQuantity — exceeds available stock throws IllegalArgumentException")
    void updateQuantity_exceedsStock_throws() {
        CartItem item = new CartItem(cart, product, "S", "Navy", 1);
        item.setId(7L);
        when(cartItemRepository.findByIdAndCartUserId(7L, 1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> cartService.updateQuantity(1L, 7L, 9))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only 5 left");
    }

    @Test
    @DisplayName("updateQuantity — zero quantity delegates to removeItem")
    void updateQuantity_zero_removesItem() {
        CartItem item = new CartItem(cart, product, "S", "Navy", 1);
        item.setId(7L);
        cart.addItem(item);
        when(cartItemRepository.findByIdAndCartUserId(7L, 1L)).thenReturn(Optional.of(item));

        CartResponseDto response = cartService.updateQuantity(1L, 7L, 0);

        assertThat(response.items()).isEmpty();
        verify(cartItemRepository).delete(item);
    }

    @Test
    @DisplayName("clear — removes all items from existing cart")
    void clear_removesItems() {
        CartItem item = new CartItem(cart, product, "S", "Navy", 1);
        cart.addItem(item);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        cartService.clear(1L);

        verify(cartItemRepository).deleteByCartId(100L);
        assertThat(cart.getItems()).isEmpty();
    }

    @Test
    @DisplayName("getOrCreateCart — creates new cart for new user")
    void getOrCreateCart_createsCart_forNewUser() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        Cart result = cartService.getOrCreateCart(1L);

        assertThat(result).isNotNull();
        verify(cartRepository).save(any(Cart.class));
    }
}
