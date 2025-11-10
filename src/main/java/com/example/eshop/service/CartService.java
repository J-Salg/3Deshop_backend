package com.example.eshop.service;

import com.example.eshop.dto.cart.AddToCartRequest;
import com.example.eshop.dto.cart.CartResponse;
import com.example.eshop.dto.cart.UpdateCartItemRequest;
import com.example.eshop.entity.Cart;
import com.example.eshop.entity.CartItem;
import com.example.eshop.entity.Product;
import com.example.eshop.entity.User;
import com.example.eshop.exception.ForbiddenException;
import com.example.eshop.exception.InsufficientStockException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.CartMapper;
import com.example.eshop.repository.CartItemRepository;
import com.example.eshop.repository.CartRepository;
import com.example.eshop.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CartMapper cartMapper;
    private final UserService userService;

    public CartResponse getCurrentUserCart() {
        User user = userService.getCurrentUser();
        Cart cart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));
        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse addToCart(AddToCartRequest request) {
        User user = userService.getCurrentUser();

        Cart cart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));

        Product product = productRepository.findByIdAndActiveTrue(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", request.getProductId()));

        if (product.getStock() < request.getQuantity()) {
            throw new InsufficientStockException(
                    product.getName(),
                    request.getQuantity(),
                    product.getStock()
            );
        }

        Optional<CartItem> existingItem = cartItemRepository
                .findByCartIdAndProductId(cart.getId(), product.getId());

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            int newQuantity = item.getQuantity() + request.getQuantity();

            if (product.getStock() < newQuantity) {
                throw new InsufficientStockException(
                        product.getName(),
                        newQuantity,
                        product.getStock()
                );
            }

            item.setQuantity(newQuantity);
            cartItemRepository.save(item);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(request.getQuantity())
                    .price(product.getPrice())
                    .build();
            cartItemRepository.save(newItem);
        }

        Cart updatedCart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));

        return cartMapper.toResponse(updatedCart);
    }

    @Transactional
    public CartResponse updateCartItem(Long itemId, UpdateCartItemRequest request) {
        User user = userService.getCurrentUser();

        CartItem cartItem = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", "id", itemId));

        if (!cartItem.getCart().getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("This cart item does not belong to you");
        }

        if (cartItem.getProduct().getStock() < request.getQuantity()) {
            throw new InsufficientStockException(
                    cartItem.getProduct().getName(),
                    request.getQuantity(),
                    cartItem.getProduct().getStock()
            );

        }

        cartItem.setQuantity(request.getQuantity());
        cartItemRepository.save(cartItem);

        Cart updatedCart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));

        return cartMapper.toResponse(updatedCart);
    }

    @Transactional
    public CartResponse removeFromCart(Long itemId) {
        User user = userService.getCurrentUser();

        CartItem cartItem = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item", "id", itemId));

        if (!cartItem.getCart().getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("This cart item does not belong to you");
        }

        cartItemRepository.delete(cartItem);

        Cart updatedCart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));

        return cartMapper.toResponse(updatedCart);
    }

    @Transactional
    public void clearCart() {
        User user = userService.getCurrentUser();
        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));

        cartItemRepository.deleteAllByCartId(cart.getId());
    }

}
