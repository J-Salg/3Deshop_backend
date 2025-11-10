package com.example.eshop.repository;

import com.example.eshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByCategoryIdAndActiveTrue(Long categoryId, Pageable pageable);

    @Query( "SELECT p " +
            "FROM Product p " +
            "WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')) " +
                "AND p.active = true")
    Page<Product> searchByName(@Param("name") String name, Pageable pageable);

    @Query( "SELECT p " +
            "FROM Product p " +
            "WHERE p.price BETWEEN :minPrice " +
                "AND :maxPrice " +
                "AND p.active = true")
    Page<Product> findByPriceRange(@Param("minPrice")BigDecimal minPrice,
                                   @Param("maxPrice") BigDecimal maxPrice,
                                   Pageable pageable);

    @Query(" SELECT p " +
            "FROM Product p " +
            "WHERE p.stock > 0 " +
                "AND p.active = true")
    Page<Product> findAvailableProducts(Pageable pageable);

    @Query(" SELECT p " +
            "FROM Product p " +
            "WHERE p.category.id = :categoryId " +
                "AND p.stock > 0 " +
                "AND p.active = true")
    Page<Product> findAvailableProductsByCategory(
            @Param("categoryId") Long categoryId,
            Pageable pageable);

    @Query( "SELECT p " +
            "FROM Product p " +
            "WHERE " +
                "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                "AND p.active = true")
    Page<Product> searchProducts(@Param("keyword") String keyword, Pageable pageable);

    @Query(" SELECT p " +
            "FROM Product p " +
            "WHERE p.active = true ORDER BY p.createdAt DESC")
    List<Product> findFeaturedProducts(Pageable pageable);

    boolean existsByIdAndActiveTrue(Long id);

    Optional<Product> findByIdAndActiveTrue(Long id);

    boolean existsByCategoryId(Long categoryId);
    boolean existsByCategoryIdAndActiveTrue(Long categoryId);
    List<Product> findAllByCategoryIdAndActiveFalse(Long categoryId);
}
