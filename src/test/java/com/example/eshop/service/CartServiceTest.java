package com.example.eshop.service;

import com.example.eshop.dto.cart.AddToCartRequest;
import com.example.eshop.dto.cart.CartResponse;
import com.example.eshop.dto.cart.UpdateCartItemRequest;
import com.example.eshop.entity.*;
import com.example.eshop.exception.ForbiddenException;
import com.example.eshop.exception.InsufficientStockException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.CartMapper;
import com.example.eshop.repository.CartItemRepository;
import com.example.eshop.repository.CartRepository;
import com.example.eshop.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartService Unit Tests")
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartMapper cartMapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Cart cart;
    private Product product;
    private CartItem cartItem;
    private Category category;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();

        category = Category.builder()
                .id(1L)
                .name("Electronics")
                .build();

        product = Product.builder()
                .id(1L)
                .name("Laptop")
                .price(new BigDecimal("1500.00"))
                .stock(10)
                .category(category)
                .active(true)
                .build();

        cart = Cart.builder()
                .id(1L)
                .user(user)
                .items(new ArrayList<>())
                .build();

        cartItem = CartItem.builder()
                .id(1L)
                .cart(cart)
                .product(product)
                .quantity(2)
                .price(new BigDecimal("1500.00"))
                .build();
    }

    @Test
    @DisplayName("Should get current user cart successfully")
    void shouldGetCurrentUserCartSuccessfully() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .totalItems(0)
                .totalPrice(BigDecimal.ZERO)
                .build();

        when(cartMapper.toResponse(any(Cart.class))).thenReturn(expectedResponse);

        CartResponse result = cartService.getCurrentUserCart();

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);

        verify(userService).getCurrentUser();
        verify(cartRepository).findByUserIdWithItems(1L);
        verify(cartMapper).toResponse(cart);
    }

    @Test
    @DisplayName("Should throw exception when cart not found")
    void shouldThrowExceptionWhenCartNotFound() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.getCurrentUserCart())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cart not found");

        verify(cartRepository).findByUserIdWithItems(1L);
        verify(cartMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("Should add product to cart successfully")
    void shouldAddProductToCartSuccessfully() {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(1L)
                .quantity(2)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndActiveTrue(anyLong())).thenReturn(Optional.of(product));
        when(cartItemRepository.findByCartIdAndProductId(anyLong(), anyLong()))
                .thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(cartItem);

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .totalItems(2)
                .totalPrice(new BigDecimal("3000.00"))
                .build();

        when(cartMapper.toResponse(any(Cart.class))).thenReturn(expectedResponse);

        CartResponse result = cartService.addToCart(request);

        assertThat(result).isNotNull();
        assertThat(result.getTotalItems()).isEqualTo(2);

        verify(productRepository).findByIdAndActiveTrue(1L);
        verify(cartItemRepository).findByCartIdAndProductId(1L, 1L);
        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    @DisplayName("Should throw exception when product not found")
    void shouldThrowExceptionWhenProductNotFound() {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(999L)
                .quantity(2)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndActiveTrue(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.addToCart(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");

        verify(productRepository).findByIdAndActiveTrue(999L);
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when insufficient stock")
    void shouldThrowExceptionWhenInsufficientStock() {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(1L)
                .quantity(20)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndActiveTrue(anyLong())).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> cartService.addToCart(request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock");

        verify(productRepository).findByIdAndActiveTrue(1L);
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should update existing cart item quantity")
    void shouldUpdateExistingCartItemQuantity() {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(1L)
                .quantity(3)
                .build();

        CartItem existingItem = CartItem.builder()
                .id(1L)
                .cart(cart)
                .product(product)
                .quantity(2)
                .price(new BigDecimal("1500.00"))
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndActiveTrue(anyLong())).thenReturn(Optional.of(product));
        when(cartItemRepository.findByCartIdAndProductId(anyLong(), anyLong()))
                .thenReturn(Optional.of(existingItem));
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(existingItem);

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .totalItems(5)
                .totalPrice(new BigDecimal("7500.00"))
                .build();

        when(cartMapper.toResponse(any(Cart.class))).thenReturn(expectedResponse);

        CartResponse result = cartService.addToCart(request);

        assertThat(result).isNotNull();
        assertThat(existingItem.getQuantity()).isEqualTo(5);

        verify(cartItemRepository).save(existingItem);
    }

    @Test
    @DisplayName("Should update cart item quantity successfully")
    void shouldUpdateCartItemQuantitySuccessfully() {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartItemRepository.findById(anyLong())).thenReturn(Optional.of(cartItem));
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(cartItem);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .totalItems(5)
                .build();

        when(cartMapper.toResponse(any(Cart.class))).thenReturn(expectedResponse);

        CartResponse result = cartService.updateCartItem(1L, request);

        assertThat(result).isNotNull();
        assertThat(cartItem.getQuantity()).isEqualTo(5);

        verify(cartItemRepository).findById(1L);
        verify(cartItemRepository).save(cartItem);
    }

    @Test
    @DisplayName("Should throw exception when cart item not found")
    void shouldThrowExceptionWhenCartItemNotFound() {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartItemRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.updateCartItem(999L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cart item not found");

        verify(cartItemRepository).findById(999L);
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when cart item does not belong to user")
    void shouldThrowExceptionWhenCartItemDoesNotBelongToUser() {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        User anotherUser = User.builder()
                .id(2L)
                .username("anotheruser")
                .build();

        Cart anotherCart = Cart.builder()
                .id(2L)
                .user(anotherUser)
                .build();

        CartItem itemFromAnotherUser = CartItem.builder()
                .id(1L)
                .cart(anotherCart)
                .product(product)
                .quantity(2)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartItemRepository.findById(anyLong())).thenReturn(Optional.of(itemFromAnotherUser));

        assertThatThrownBy(() -> cartService.updateCartItem(1L, request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("does not belong");

        verify(cartItemRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when insufficient stock on update")
    void shouldThrowExceptionWhenInsufficientStockOnUpdate() {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(20)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartItemRepository.findById(anyLong())).thenReturn(Optional.of(cartItem));

        assertThatThrownBy(() -> cartService.updateCartItem(1L, request))
                .isInstanceOf(InsufficientStockException.class);

        verify(cartItemRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should remove item from cart successfully")
    void shouldRemoveItemFromCartSuccessfully() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(cartItemRepository.findById(anyLong())).thenReturn(Optional.of(cartItem));
        doNothing().when(cartItemRepository).delete(any(CartItem.class));
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));

        CartResponse expectedResponse = CartResponse.builder()
                .id(1L)
                .totalItems(0)
                .build();

        when(cartMapper.toResponse(any(Cart.class))).thenReturn(expectedResponse);

        CartResponse result = cartService.removeFromCart(1L);

        assertThat(result).isNotNull();

        verify(cartItemRepository).findById(1L);
        verify(cartItemRepository).delete(cartItem);
    }

    @Test
    @DisplayName("Should clear cart successfully")
    void shouldClearCartSuccessfully() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserId(anyLong())).thenReturn(Optional.of(cart));
        doNothing().when(cartItemRepository).deleteAllByCartId(anyLong());

        cartService.clearCart();

        verify(cartRepository).findByUserId(1L);
        verify(cartItemRepository).deleteAllByCartId(1L);
    }

    @Test
    @DisplayName("Should throw exception when clearing non-existent cart")
    void shouldThrowExceptionWhenClearingNonExistentCart() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserId(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.clearCart())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cart not found");

        verify(cartItemRepository, never()).deleteAllByCartId(anyLong());
    }
}