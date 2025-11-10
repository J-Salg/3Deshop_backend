package com.example.eshop.repository;

import com.example.eshop.entity.OrderItem;
import com.example.eshop.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderId(Long orderId);

    List<OrderItem> findByProductId(Long productId);

    @Query( "SELECT COUNT(oi) " +
            "FROM OrderItem oi " +
            "WHERE oi.product.id = :productId")
    Long countSalesByProductId(@Param("productId") Long productId);

    @Query( "SELECT oi.product.id, oi.product.name, SUM(oi.quantity) as totalSold " +
            "FROM OrderItem oi " +
            "GROUP BY oi.product.id, oi.product.name " +
            "ORDER BY totalSold DESC")
    List<Object[]> findBestSellingProducts();

    void deleteByOrderId(Long orderId);

    @Query("select case when count(oi)>0 then true else false end " +
            "from OrderItem oi join oi.order o " +
            "where oi.product.id = :productId and o.status not in :allowed")
    boolean existsReferencingProductWithOrderStatusNotIn(Long productId, Collection<OrderStatus> allowed);

    List<OrderItem> findAllByProductId(Long productId);

}
