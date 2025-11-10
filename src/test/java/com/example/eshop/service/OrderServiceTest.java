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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private MapperUtil mapperUtil;

    @Mock
    private UserService userService;

    @InjectMocks
    private OrderService orderService;

    private User user;
    private Cart cart;
    private Product product;
    private CartItem cartItem;
    private Order order;
    private Category category;
    private CheckoutRequest checkoutRequest;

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

        cartItem = CartItem.builder()
                .id(1L)
                .product(product)
                .quantity(2)
                .price(new BigDecimal("1500.00"))
                .build();

        List<CartItem> items = new ArrayList<>();
        items.add(cartItem);

        cart = Cart.builder()
                .id(1L)
                .user(user)
                .items(items)
                .build();

        order = Order.builder()
                .id(1L)
                .orderNumber("ORD-123456789")
                .user(user)
                .totalPrice(new BigDecimal("3000.00"))
                .status(OrderStatus.PENDING)
                .items(new ArrayList<>())
                .build();

        checkoutRequest = CheckoutRequest.builder()
                .shippingAddress("123 Main St")
                .shippingCity("New York")
                .shippingPostalCode("10001")
                .shippingCountry("USA")
                .phoneNumber("+1234567890")
                .notes("Test notes")
                .build();
    }

    @Test
    @DisplayName("Should checkout successfully")
    void shouldCheckoutSuccessfully() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));
        when(orderMapper.toEntity(any(CheckoutRequest.class), any(User.class))).thenReturn(order);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(productRepository.save(any(Product.class))).thenReturn(product);
        doNothing().when(cartItemRepository).deleteAllByCartId(anyLong());

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(1L)
                .orderNumber("ORD-123456789")
                .totalPrice(new BigDecimal("3000.00"))
                .build();

        when(orderMapper.toResponse(any(Order.class))).thenReturn(expectedResponse);

        OrderResponse result = orderService.checkout(checkoutRequest);

        assertThat(result).isNotNull();
        assertThat(result.getOrderNumber()).isEqualTo("ORD-123456789");
        assertThat(product.getStock()).isEqualTo(8);

        verify(cartRepository).findByUserIdWithItems(1L);
        verify(orderRepository).save(any(Order.class));
        verify(productRepository).save(product);
        verify(cartItemRepository).deleteAllByCartId(1L);
    }

    @Test
    @DisplayName("Should throw exception when cart is empty")
    void shouldThrowExceptionWhenCartIsEmpty() {
        Cart emptyCart = Cart.builder()
                .id(1L)
                .user(user)
                .items(new ArrayList<>())
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(emptyCart));

        assertThatThrownBy(() -> orderService.checkout(checkoutRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("empty cart");

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when product is inactive")
    void shouldThrowExceptionWhenProductIsInactive() {
        product.setActive(false);

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> orderService.checkout(checkoutRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no longer available");

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when insufficient stock at checkout")
    void shouldThrowExceptionWhenInsufficientStockAtCheckout() {
        product.setStock(1);

        when(userService.getCurrentUser()).thenReturn(user);
        when(cartRepository.findByUserIdWithItems(anyLong())).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> orderService.checkout(checkoutRequest))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock");

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get current user orders successfully")
    void shouldGetCurrentUserOrdersSuccessfully() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Order> orderPage = new PageImpl<>(List.of(order));

        PageResponse<OrderSummaryResponse> expectedResponse = PageResponse.<OrderSummaryResponse>builder()
                .content(List.of())
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1L)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByUserId(anyLong(), any(Pageable.class))).thenReturn(orderPage);
        when(mapperUtil.toPageResponse(any(Page.class), any())).thenReturn(expectedResponse);

        PageResponse<OrderSummaryResponse> result = orderService.getCurrentUserOrders(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1L);

        verify(orderRepository).findByUserId(1L, pageable);
    }

    @Test
    @DisplayName("Should get order by ID successfully")
    void shouldGetOrderByIdSuccessfully() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByIdWithItems(anyLong())).thenReturn(Optional.of(order));

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(1L)
                .orderNumber("ORD-123456789")
                .build();

        when(orderMapper.toResponse(any(Order.class))).thenReturn(expectedResponse);

        OrderResponse result = orderService.getOrderById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);

        verify(orderRepository).findByIdWithItems(1L);
    }

    @Test
    @DisplayName("Should throw exception when order not found")
    void shouldThrowExceptionWhenOrderNotFound() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByIdWithItems(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Order");

        verify(orderRepository).findByIdWithItems(999L);
    }

    @Test
    @DisplayName("Should throw exception when order does not belong to user")
    void shouldThrowExceptionWhenOrderDoesNotBelongToUser() {
        User anotherUser = User.builder()
                .id(2L)
                .username("anotheruser")
                .build();

        Order orderFromAnotherUser = Order.builder()
                .id(1L)
                .user(anotherUser)
                .build();

        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByIdWithItems(anyLong()))
                .thenReturn(Optional.of(orderFromAnotherUser));

        assertThatThrownBy(() -> orderService.getOrderById(1L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("permission");

        verify(orderRepository).findByIdWithItems(1L);
    }

    @Test
    @DisplayName("Should cancel order successfully")
    void shouldCancelOrderSuccessfully() {
        OrderItem orderItem = OrderItem.builder()
                .id(1L)
                .product(product)
                .quantity(2)
                .price(new BigDecimal("1500.00"))
                .build();

        order.addItem(orderItem);

        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByIdWithItems(anyLong())).thenReturn(Optional.of(order));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(1L)
                .status("CANCELLED")
                .build();

        when(orderMapper.toResponse(any(Order.class))).thenReturn(expectedResponse);

        OrderResponse result = orderService.cancelOrder(1L);

        assertThat(result).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(product.getStock()).isEqualTo(12);

        verify(orderRepository).save(order);
        verify(productRepository).save(product);
    }

    @Test
    @DisplayName("Should throw exception when cancelling non-pending order")
    void shouldThrowExceptionWhenCancellingNonPendingOrder() {
        order.setStatus(OrderStatus.SHIPPED);

        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByIdWithItems(anyLong())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be cancelled");

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get order by order number successfully")
    void shouldGetOrderByOrderNumberSuccessfully() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(orderRepository.findByOrderNumber(anyString())).thenReturn(Optional.of(order));

        OrderResponse expectedResponse = OrderResponse.builder()
                .orderNumber("ORD-123456789")
                .build();

        when(orderMapper.toResponse(any(Order.class))).thenReturn(expectedResponse);

        OrderResponse result = orderService.getOrderByOrderNumber("ORD-123456789");

        assertThat(result).isNotNull();
        assertThat(result.getOrderNumber()).isEqualTo("ORD-123456789");

        verify(orderRepository).findByOrderNumber("ORD-123456789");
    }

    @Test
    @DisplayName("Should get all orders (admin)")
    void shouldGetAllOrdersAdmin() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Order> orderPage = new PageImpl<>(List.of(order));

        PageResponse<OrderSummaryResponse> expectedResponse = PageResponse.<OrderSummaryResponse>builder()
                .content(List.of())
                .totalElements(1L)
                .build();

        when(orderRepository.findAll(any(Pageable.class))).thenReturn(orderPage);
        when(mapperUtil.toPageResponse(any(Page.class), any())).thenReturn(expectedResponse);

        PageResponse<OrderSummaryResponse> result = orderService.getAllOrders(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1L);

        verify(orderRepository).findAll(pageable);
    }

    @Test
    @DisplayName("Should update order status (admin)")
    void shouldUpdateOrderStatusAdmin() {
        UpdateOrderStatusRequest request = UpdateOrderStatusRequest.builder()
                .status("SHIPPED")
                .build();

        when(orderRepository.findById(anyLong())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        OrderResponse expectedResponse = OrderResponse.builder()
                .id(1L)
                .status("SHIPPED")
                .build();

        when(orderMapper.toResponse(any(Order.class))).thenReturn(expectedResponse);

        OrderResponse result = orderService.updateOrderStatus(1L, request);

        assertThat(result).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(order.getShippedAt()).isNotNull();

        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Should get orders by status (admin)")
    void shouldGetOrdersByStatusAdmin() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Order> orderPage = new PageImpl<>(List.of(order));

        PageResponse<OrderSummaryResponse> expectedResponse = PageResponse.<OrderSummaryResponse>builder()
                .content(List.of())
                .build();

        when(orderRepository.findByStatus(any(OrderStatus.class), any(Pageable.class)))
                .thenReturn(orderPage);
        when(mapperUtil.toPageResponse(any(Page.class), any())).thenReturn(expectedResponse);

        PageResponse<OrderSummaryResponse> result = orderService.getOrdersByStatus(OrderStatus.PENDING, pageable);

        assertThat(result).isNotNull();

        verify(orderRepository).findByStatus(OrderStatus.PENDING, pageable);
    }
}