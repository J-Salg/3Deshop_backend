package com.example.eshop.repository;

import com.example.eshop.entity.Category;
import com.example.eshop.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ProductRepository Tests")
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category category;
    private Product product1;
    private Product product2;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        category = Category.builder()
                .name("Electronics")
                .description("Electronic products")
                .build();
        category = categoryRepository.save(category);

        product1 = Product.builder()
                .name("Gaming Laptop")
                .description("High-end gaming laptop")
                .price(new BigDecimal("2000.00"))
                .stock(10)
                .category(category)
                .active(true)
                .build();
        product1 = productRepository.save(product1);

        product2 = Product.builder()
                .name("Office Laptop")
                .description("Business laptop")
                .price(new BigDecimal("1000.00"))
                .stock(5)
                .category(category)
                .active(true)
                .build();
        product2 = productRepository.save(product2);
    }

    @Test
    @DisplayName("Should find product by ID and active true")
    void shouldFindProductByIdAndActiveTrue() {
        Optional<Product> found = productRepository.findByIdAndActiveTrue(product1.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Gaming Laptop");
    }

    @Test
    @DisplayName("Should not find inactive product by ID")
    void shouldNotFindInactiveProductById() {
        product1.setActive(false);
        productRepository.save(product1);

        Optional<Product> found = productRepository.findByIdAndActiveTrue(product1.getId());

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find products by category ID")
    void shouldFindProductsByCategoryId() {
        Page<Product> products = productRepository.findByCategoryIdAndActiveTrue(
                category.getId(),
                PageRequest.of(0, 10)
        );

        assertThat(products.getContent()).hasSize(2);
        assertThat(products.getContent())
                .extracting(Product::getName)
                .contains("Gaming Laptop", "Office Laptop");
    }

    @Test
    @DisplayName("Should search products by name")
    void shouldSearchProductsByName() {
        Page<Product> products = productRepository.searchByName(
                "gaming",
                PageRequest.of(0, 10)
        );

        assertThat(products.getContent()).hasSize(1);
        assertThat(products.getContent().get(0).getName()).isEqualTo("Gaming Laptop");
    }

    @Test
    @DisplayName("Should find products by price range")
    void shouldFindProductsByPriceRange() {
        Page<Product> products = productRepository.findByPriceRange(
                new BigDecimal("900.00"),
                new BigDecimal("1500.00"),
                PageRequest.of(0, 10)
        );

        assertThat(products.getContent()).hasSize(1);
        assertThat(products.getContent().get(0).getName()).isEqualTo("Office Laptop");
    }

    @Test
    @DisplayName("Should search products by keyword in name or description")
    void shouldSearchProductsByKeyword() {
        Page<Product> products = productRepository.searchProducts(
                "laptop",
                PageRequest.of(0, 10)
        );

        assertThat(products.getContent()).hasSize(2);
    }

    @Test
    @DisplayName("Should find only active products")
    void shouldFindOnlyActiveProducts() {
        product2.setActive(false);
        productRepository.save(product2);

        Page<Product> products = productRepository.findByActiveTrue(PageRequest.of(0, 10));

        assertThat(products.getContent()).hasSize(1);
        assertThat(products.getContent().get(0).getName()).isEqualTo("Gaming Laptop");
    }
}