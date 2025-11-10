package com.example.eshop.controller;

import com.example.eshop.dto.product.ProductRequest;
import com.example.eshop.entity.Category;
import com.example.eshop.entity.Product;
import com.example.eshop.entity.Role;
import com.example.eshop.entity.User;
import com.example.eshop.repository.CategoryRepository;
import com.example.eshop.repository.ProductRepository;
import com.example.eshop.repository.UserRepository;
import com.example.eshop.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("ProductController Integration Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private Category category;
    private Product product;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        User admin = User.builder()
                .username("admin")
                .email("admin@test.com")
                .password(passwordEncoder.encode("admin123"))
                .firstName("Admin")
                .lastName("User")
                .role(Role.ROLE_ADMIN)
                .enabled(true)
                .build();
        admin = userRepository.save(admin);
        adminToken = jwtService.generateToken(admin);

        category = Category.builder()
                .name("Electronics")
                .description("Electronic products")
                .build();
        category = categoryRepository.save(category);

        product = Product.builder()
                .name("Test Laptop")
                .description("Test gaming laptop")
                .price(new BigDecimal("1500.00"))
                .stock(10)
                .category(category)
                .active(true)
                .build();
        product = productRepository.save(product);
    }

    @Test
    @DisplayName("Should get all products without authentication")
    void shouldGetAllProductsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].name").value("Test Laptop"));
    }

    @Test
    @DisplayName("Should get product by ID")
    void shouldGetProductById() throws Exception {
        mockMvc.perform(get("/api/products/{id}", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(product.getId()))
                .andExpect(jsonPath("$.data.name").value("Test Laptop"))
                .andExpect(jsonPath("$.data.price").value(1500.00));
    }

    @Test
    @DisplayName("Should return 404 when product not found")
    void shouldReturn404WhenProductNotFound() throws Exception {
        mockMvc.perform(get("/api/products/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    @DisplayName("Should create product with admin token")
    void shouldCreateProductWithAdminToken() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("New Laptop")
                .description("Brand new laptop")
                .price(new BigDecimal("2000.00"))
                .stock(5)
                .categoryId(category.getId())
                .active(true)
                .build();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("New Laptop"))
                .andExpect(jsonPath("$.data.price").value(2000.00));
    }

    @Test
    @DisplayName("Should return 403 when creating product without token")
    void shouldReturn401WhenCreatingProductWithoutToken() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("New Laptop")
                .description("Brand new laptop")
                .price(new BigDecimal("2000.00"))
                .stock(5)
                .categoryId(category.getId())
                .active(true)
                .build();

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should update product with admin token")
    void shouldUpdateProductWithAdminToken() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("Updated Laptop")
                .description("Updated description")
                .price(new BigDecimal("1800.00"))
                .stock(15)
                .categoryId(category.getId())
                .active(true)
                .build();

        mockMvc.perform(put("/api/products/{id}", product.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Updated Laptop"))
                .andExpect(jsonPath("$.data.price").value(1800.00));
    }

    @Test
    @DisplayName("Should delete product with admin token")
    void shouldDeleteProductWithAdminToken() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", product.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Should search products by keyword")
    void shouldSearchProductsByKeyword() throws Exception {
        mockMvc.perform(get("/api/products/search")
                        .param("keyword", "laptop")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("Should filter products by category")
    void shouldFilterProductsByCategory() throws Exception {
        mockMvc.perform(get("/api/products/category/{categoryId}", category.getId())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(1)));
    }

    @Test
    @DisplayName("Should return 400 when creating product with invalid data")
    void shouldReturn400WhenCreatingProductWithInvalidData() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("")
                .description("Test")
                .price(new BigDecimal("-10.00"))
                .stock(-5)
                .categoryId(category.getId())
                .build();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }
}