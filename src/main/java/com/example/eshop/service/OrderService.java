package com.example.eshop.service;

import com.example.eshop.dto.PageResponse;
import com.example.eshop.dto.order.CheckoutRequest;
import com.example.eshop.dto.order.OrderResponse;
import com.example.eshop.dto.order.OrderSummaryResponse;
import com.example.eshop.dto.order.UpdateOrderStatusRequest;
import com.example.eshop.entity.*;
import com.example.eshop.exception.BadRequestException;
import com.example.eshop.exception.ForbiddenException;
import com.example.eshop.exception.InsufficientStockException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.MapperUtil;
import com.example.eshop.mapper.OrderMapper;
import com.example.eshop.repository.CartItemRepository;
import com.example.eshop.repository.CartRepository;
import com.example.eshop.repository.OrderRepository;
import com.example.eshop.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final OrderMapper orderMapper;
    private final MapperUtil mapperUtil;
    private final UserService userService;

    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        User user = userService.getCurrentUser();

        Cart cart = cartRepository.findByUserIdWithItems(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for current user"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cannot checkout with an empty cart");
        }

        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            if (!product.isActive()) {
                throw new BadRequestException("Product '" + product.getName() + "' is no longer available");
            }
            if (product.getStock() < cartItem.getQuantity()) {
                throw new InsufficientStockException(
                        product.getName(),
                        cartItem.getQuantity(),
                        product.getStock()
                );
            }
        }

        Order order = orderMapper.toEntity(request, user);
        order.setTotalPrice(cart.getTotalPrice());
        order.setStatus(OrderStatus.PENDING);

        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .price(cartItem.getPrice())
                    .productName(product.getName())
                    .build();

            order.addItem(orderItem);

            product.setStock(product.getStock() - cartItem.getQuantity());
            productRepository.save(product);
        }

        Order savedOrder = orderRepository.save(order);

        cartItemRepository.deleteAllByCartId(cart.getId());

        return orderMapper.toResponse(savedOrder);
    }

    public PageResponse<OrderSummaryResponse> getCurrentUserOrders(Pageable pageable) {
        User user = userService.getCurrentUser();
        Page<Order> orderPage = orderRepository.findByUserId(user.getId(), pageable);
        return mapperUtil.toPageResponse(orderPage, orderMapper::toSummaryResponse);
    }

    public OrderResponse getOrderById(Long orderId) {
        User user = userService.getCurrentUser();

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You don't have permission to access this order");
        }

        return orderMapper.toResponse(order);
    }

    public OrderResponse getOrderByOrderNumber(String orderNumber) {
        User user = userService.getCurrentUser();

        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderNumber", orderNumber));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You don't have permission to access this order");
        }

        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        User user = userService.getCurrentUser();

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You don't have permission to cancel this order");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Order cannot be cancelled. Current status: " + order.getStatus());
        }

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order updatedOrder = orderRepository.save(order);

        return orderMapper.toResponse(updatedOrder);
    }

    public PageResponse<OrderSummaryResponse> getAllOrders(Pageable pageable) {
        Page<Order> orderPage = orderRepository.findAll(pageable);
        return mapperUtil.toPageResponse(orderPage, orderMapper::toSummaryResponse);
    }

    public PageResponse<OrderSummaryResponse> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        Page<Order> orderPage = orderRepository.findByStatus(status, pageable);
        return mapperUtil.toPageResponse(orderPage, orderMapper::toSummaryResponse);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        OrderStatus newStatus = OrderStatus.valueOf(request.getStatus());
        order.setStatus(newStatus);

        if (newStatus == OrderStatus.SHIPPED) {
            order.setShippedAt(LocalDateTime.now());
        } else if (newStatus == OrderStatus.DELIVERED) {
            order.setDeliveredAt(LocalDateTime.now());
        }

        Order updatedOrder = orderRepository.save(order);
        return orderMapper.toResponse(updatedOrder);
    }

    public OrderResponse getOrderByIdAdmin(Long orderId) {
        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return orderMapper.toResponse(order);
    }

}
