package com.example.eshop.mapper;

import com.example.eshop.dto.order.CheckoutRequest;
import com.example.eshop.dto.order.OrderItemResponse;
import com.example.eshop.dto.order.OrderResponse;
import com.example.eshop.dto.order.OrderSummaryResponse;
import com.example.eshop.entity.Order;
import com.example.eshop.entity.OrderItem;
import com.example.eshop.entity.OrderStatus;
import com.example.eshop.entity.User;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        if (order == null) {
            return null;
        }

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .items(order.getItems() != null ?
                        order.getItems().stream()
                                .map(this::toOrderItemResponse)
                                .collect(Collectors.toList()) :
                        null)
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus().name())
                .shippingAddress(order.getShippingAddress())
                .shippingCity(order.getShippingCity())
                .shippingPostalCode(order.getShippingPostalCode())
                .shippingCountry(order.getShippingCountry())
                .phoneNumber(order.getPhoneNumber())
                .notes(order.getNotes())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .shippedAt(order.getShippedAt())
                .deliveredAt(order.getDeliveredAt())
                .build();
    }

    public OrderSummaryResponse toSummaryResponse(Order order) {
        if (order == null) {
            return null;
        }

        return OrderSummaryResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus().name())
                .itemCount(order.getItems() != null ? order.getItems().size() : 0)
                .createdAt(order.getCreatedAt())
                .build();
    }

    public OrderItemResponse toOrderItemResponse(OrderItem orderItem) {
        if (orderItem == null) {
            return null;
        }

        return OrderItemResponse.builder()
                .id(orderItem.getId())
                .productId(orderItem.getProduct() != null ? orderItem.getProduct().getId() : null)
                .productName(orderItem.getProductName())
                .quantity(orderItem.getQuantity())
                .price(orderItem.getPrice())
                .subtotal(orderItem.getSubtotal())
                .build();
    }

    public Order toEntity(CheckoutRequest request, User user) {
        if (request == null) {
            return null;
        }

        return Order.builder()
                .user(user)
                .status(OrderStatus.PENDING)
                .shippingAddress(request.getShippingAddress())
                .shippingCity(request.getShippingCity())
                .shippingPostalCode(request.getShippingPostalCode())
                .shippingCountry(request.getShippingCountry())
                .phoneNumber(request.getPhoneNumber())
                .notes(request.getNotes())
                .build();
    }


}
