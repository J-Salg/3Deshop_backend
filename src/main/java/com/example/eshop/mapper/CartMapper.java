package com.example.eshop.mapper;

import com.example.eshop.dto.cart.CartItemResponse;
import com.example.eshop.dto.cart.CartResponse;
import com.example.eshop.entity.Cart;
import com.example.eshop.entity.CartItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CartMapper {

    private final ProductMapper productMapper;

    public CartResponse toResponse(Cart cart) {
        if (cart == null) {
            return null;
        }

        return CartResponse.builder()
                .id(cart.getId())
                .items(cart.getItems() != null ?
                        cart.getItems().stream()
                                .map(this::toCartItemResponse)
                                .collect(Collectors.toList()) :
                        null)
                .totalItems(cart.getTotalItems())
                .totalPrice(cart.getTotalPrice())
                .build();
    }

    public CartItemResponse toCartItemResponse(CartItem cartItem) {
        if (cartItem == null) {
            return null;
        }

        return CartItemResponse.builder()
                .id(cartItem.getId())
                .product(productMapper.toSummaryResponse(cartItem.getProduct()))
                .quantity(cartItem.getQuantity())
                .price(cartItem.getPrice())
                .subtotal(cartItem.getSubtotal())
                .addedAt(cartItem.getAddedAt())
                .build();
    }


}
