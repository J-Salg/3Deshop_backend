package com.example.eshop.repository;

import com.example.eshop.entity.Order;
import com.example.eshop.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUserId(Long userId, Pageable pageable);

    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Order> findByOrderNumber(String orderNumber);

    @Query( "SELECT o " +
            "FROM Order o LEFT JOIN FETCH o.items " +
            "WHERE o.id = :orderId")
    Optional<Order> findByIdWithItems(@Param("orderId") Long orderId);

    @Query( "SELECT o " +
            "FROM Order o LEFT JOIN FETCH o.items " +
            "WHERE o.user.id = :userId")
    List<Order> findByUserIdWithItems(@Param("userId") Long userId);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    Page<Order> findByUserIdAndStatus(Long userId, OrderStatus status, Pageable pageable);

    @Query( "SELECT o " +
            "FROM Order o " +
            "WHERE o.createdAt " +
                "BETWEEN :startDate AND :endDate")
    Page<Order> findByDateRange(@Param("startDate") LocalDateTime startDate,
                                @Param("endDate") LocalDateTime endDate,
                                Pageable pageable);

    @Query( "SELECT o " +
            "FROM Order o " +
            "WHERE o.user.id = :userId " +
                "AND o.createdAt BETWEEN :startDate AND :endDate")
    Page<Order> findByUserIdAndDateRange(@Param("userId") Long userId,
                                         @Param("startDate") LocalDateTime startDate,
                                         @Param("endDate") LocalDateTime endDate,
                                         Pageable pageable);

    @Query( "SELECT COUNT(o) " +
            "FROM Order o " +
            "WHERE o.user.id = :userId")
    Long countByUserId(@Param("userId") Long userId);

    Long countByStatus(OrderStatus status);

    boolean existsByOrderNumber(String orderNumber);

    @Query( "SELECT o " +
            "FROM Order o ORDER BY o.createdAt DESC")
    List<Order> findRecentOrders(Pageable pageable);

}
