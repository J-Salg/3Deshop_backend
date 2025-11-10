package com.example.eshop.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.example.eshop.dto.PageResponse;
import com.example.eshop.dto.product.ProductRequest;
import com.example.eshop.dto.product.ProductResponse;
import com.example.eshop.dto.product.ProductSummaryResponse;
import com.example.eshop.entity.Category;
import com.example.eshop.entity.Product;
import com.example.eshop.exception.InsufficientStockException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.MapperUtil;
import com.example.eshop.mapper.ProductMapper;
import com.example.eshop.repository.CategoryRepository;
import com.example.eshop.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private MapperUtil mapperUtil;

    @InjectMocks
    private ProductService productService;

    private Product product;
    private Category category;
    private ProductRequest productRequest;
    private ProductResponse productResponse;
    private ProductSummaryResponse productSummaryResponse;

    @BeforeEach
    void setUp() {
        category = Category.builder()
                .id(1L)
                .name("Electronics")
                .description("Electronic products")
                .build();

        product = Product.builder()
                .id(1L)
                .name("Laptop")
                .description("Gaming laptop")
                .price(new BigDecimal("1500.00"))
                .stock(10)
                .category(category)
                .active(true)
                .build();

        productRequest = ProductRequest.builder()
                .name("Laptop")
                .description("Gaming laptop")
                .price(new BigDecimal("1500.00"))
                .stock(10)
                .categoryId(1L)
                .active(true)
                .build();

        productResponse = ProductResponse.builder()
                .id(1L)
                .name("Laptop")
                .description("Gaming laptop")
                .price(new BigDecimal("1500.00"))
                .stock(10)
                .active(true)
                .build();

        productSummaryResponse = ProductSummaryResponse.builder()
                .id(1L)
                .name("Laptop")
                .price(new BigDecimal("1500.00"))
                .stock(10)
                .active(true)
                .build();
    }

    @Test
    @DisplayName("Should get product by ID successfully")
    void shouldGetProductByIdSuccessfully() {
        when(productRepository.findByIdAndActiveTrue(anyLong()))
                .thenReturn(Optional.of(product));
        when(productMapper.toResponse(any(Product.class)))
                .thenReturn(productResponse);

        ProductResponse result = productService.getProductById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Laptop");

        verify(productRepository).findByIdAndActiveTrue(1L);
        verify(productMapper).toResponse(product);
    }

    @Test
    @DisplayName("Should throw exception when product not found")
    void shouldThrowExceptionWhenProductNotFound() {
        when(productRepository.findByIdAndActiveTrue(anyLong()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");

        verify(productRepository).findByIdAndActiveTrue(999L);
        verify(productMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("Should create product successfully")
    void shouldCreateProductSuccessfully() {
        when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(category));
        when(productMapper.toEntity(any(ProductRequest.class), any(Category.class)))
                .thenReturn(product);
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(productMapper.toResponse(any(Product.class))).thenReturn(productResponse);

        ProductResponse result = productService.createProduct(productRequest);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Laptop");

        verify(categoryRepository).findById(1L);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("Should throw exception when category not found on create")
    void shouldThrowExceptionWhenCategoryNotFoundOnCreate() {
        when(categoryRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.createProduct(productRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");

        verify(categoryRepository).findById(1L);
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should update product successfully")
    void shouldUpdateProductSuccessfully() {
        when(productRepository.findById(anyLong())).thenReturn(Optional.of(product));
        when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(productMapper.toResponse(any(Product.class))).thenReturn(productResponse);

        ProductResponse result = productService.updateProduct(1L, productRequest);

        assertThat(result).isNotNull();

        verify(productRepository).findById(1L);
        verify(categoryRepository).findById(1L);
        verify(productMapper).updateEntityFromRequest(product, productRequest, category);
        verify(productRepository).save(product);
    }

    @Test
    @DisplayName("Should deactivate product successfully")
    void shouldDeactivateProductSuccessfully() {
        when(productRepository.findById(anyLong())).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        productService.deactivateProduct(1L);

        verify(productRepository).findById(1L);
        verify(productRepository).save(product);
        assertThat(product.isActive()).isFalse();
    }

    @Test
    @DisplayName("Should delete product successfully")
    void shouldDeleteProductSuccessfully() {
        when(productRepository.existsById(anyLong())).thenReturn(true);
        doNothing().when(productRepository).deleteById(anyLong());

        productService.deleteProduct(1L);

        verify(productRepository).existsById(1L);
        verify(productRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Should throw exception when deleting non-existent product")
    void shouldThrowExceptionWhenDeletingNonExistentProduct() {
        when(productRepository.existsById(anyLong())).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProduct(999L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository).existsById(999L);
        verify(productRepository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("Should update stock successfully")
    void shouldUpdateStockSuccessfully() {
        when(productRepository.findById(anyLong())).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        productService.updateStock(1L, 5);

        verify(productRepository).findById(1L);
        verify(productRepository).save(product);
        assertThat(product.getStock()).isEqualTo(15);
    }

    @Test
    @DisplayName("Should throw exception when insufficient stock")
    void shouldThrowExceptionWhenInsufficientStock() {
        when(productRepository.findById(anyLong())).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> productService.updateStock(1L, -15))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Laptop");

        verify(productRepository).findById(1L);
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get all products with pagination")
    void shouldGetAllProductsWithPagination() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(List.of(product));
        PageResponse<ProductSummaryResponse> expectedResponse = PageResponse.<ProductSummaryResponse>builder()
                .content(List.of(productSummaryResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1L)
                .totalPages(1)
                .build();

        when(productRepository.findByActiveTrue(any(Pageable.class))).thenReturn(productPage);
        when(mapperUtil.toPageResponse(any(Page.class), any())).thenReturn(expectedResponse);

        PageResponse<ProductSummaryResponse> result = productService.getAllProducts(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1L);

        verify(productRepository).findByActiveTrue(pageable);
    }

    @Test
    @DisplayName("Should search products by keyword")
    void shouldSearchProductsByKeyword() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(List.of(product));
        PageResponse<ProductSummaryResponse> expectedResponse = PageResponse.<ProductSummaryResponse>builder()
                .content(List.of(productSummaryResponse))
                .build();

        when(productRepository.searchProducts(anyString(), any(Pageable.class)))
                .thenReturn(productPage);
        when(mapperUtil.toPageResponse(any(Page.class), any())).thenReturn(expectedResponse);

        PageResponse<ProductSummaryResponse> result = productService.searchProducts("laptop", pageable);

        assertThat(result).isNotNull();

        verify(productRepository).searchProducts("laptop", pageable);
    }
}