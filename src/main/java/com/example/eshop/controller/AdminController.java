package com.example.eshop.controller;

import com.example.eshop.dto.ApiResponse;
import com.example.eshop.dto.PageResponse;
import com.example.eshop.dto.order.OrderResponse;
import com.example.eshop.dto.order.OrderSummaryResponse;
import com.example.eshop.dto.order.UpdateOrderStatusRequest;
import com.example.eshop.dto.user.AdminUpdateUserRequest;
import com.example.eshop.dto.user.UserResponse;
import com.example.eshop.entity.OrderStatus;
import com.example.eshop.service.OrderService;
import com.example.eshop.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final OrderService orderService;
    private final UserService userService;

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<PageResponse<OrderSummaryResponse>>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.info("Admin: Get all orders request - page: {}, size: {}", page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        PageResponse<OrderSummaryResponse> orders = orderService.getAllOrders(pageable);

        return ResponseEntity.ok(ApiResponse.success("Orders retrieved", orders));
    }


    @GetMapping("/orders/status/{status}")
    public ResponseEntity<ApiResponse<PageResponse<OrderSummaryResponse>>> getOrdersByStatus(
            @PathVariable OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.info("Admin: Get orders by status request - status: {}", status);

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        PageResponse<OrderSummaryResponse> orders = orderService.getOrdersByStatus(status, pageable);

        return ResponseEntity.ok(ApiResponse.success("Orders retrieved", orders));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(@PathVariable Long orderId) {
        log.info("Admin: Get order by id request: {}", orderId);
        OrderResponse order = orderService.getOrderByIdAdmin(orderId);
        return ResponseEntity.ok(ApiResponse.success("Order retrieved", order));
    }

    @PatchMapping("/orders/{orderId}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        log.info("Admin: Update order status request - orderId: {}, status: {}",
                orderId, request.getStatus());
        OrderResponse order = orderService.updateOrderStatus(orderId, request);
        return ResponseEntity.ok(ApiResponse.success("Order status updated successfully", order));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> getUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.info("Admin: list users - page: {}, size: {}", page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        PageResponse<UserResponse> result = userService.getAllUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success("Users retrieved", result));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(@PathVariable Long id) {
        log.info("Admin: get user {}", id);
        UserResponse res = userService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success("User retrieved", res));
    }

    @PatchMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminUpdateUserRequest request
    ) {
        log.info("Admin: update user {} - role: {}, enabled: {}", id, request.getRole(), request.getEnabled());
        UserResponse res = userService.updateUserByAdmin(id, request);
        return ResponseEntity.ok(ApiResponse.success("User updated successfully", res));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        log.info("Admin: delete user {}", id);
        userService.deleteUserByAdmin(id);
        return ResponseEntity.ok(ApiResponse.success("User deleted", null));
    }

}
