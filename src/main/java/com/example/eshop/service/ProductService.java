package com.example.eshop.service;

import com.example.eshop.dto.PageResponse;
import com.example.eshop.dto.product.ProductRequest;
import com.example.eshop.dto.product.ProductResponse;
import com.example.eshop.dto.product.ProductSummaryResponse;
import com.example.eshop.entity.Category;
import com.example.eshop.entity.OrderStatus;
import com.example.eshop.entity.Product;
import com.example.eshop.exception.BusinessRuleException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.exception.InsufficientStockException;
import com.example.eshop.mapper.MapperUtil;
import com.example.eshop.mapper.ProductMapper;
import com.example.eshop.repository.CategoryRepository;
import com.example.eshop.repository.OrderItemRepository;
import com.example.eshop.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductMapper productMapper;
    private final MapperUtil mapperUtil;

    public PageResponse<ProductSummaryResponse> getAllProducts(Pageable pageable){
        Page<Product> productPage = productRepository.findByActiveTrue(pageable);

        return mapperUtil.toPageResponse(productPage, productMapper::toSummaryResponse);
    }

    public PageResponse<ProductSummaryResponse> getProductsByCategory(Long categoryId, Pageable pageable){
        if(!categoryRepository.existsById(categoryId)){
            throw new ResourceNotFoundException("Category", "id", categoryId);
        }
        Page<Product> productPage = productRepository.findByCategoryIdAndActiveTrue(categoryId, pageable);

        return mapperUtil.toPageResponse(productPage, productMapper::toSummaryResponse);
    }

    public PageResponse<ProductSummaryResponse> searchProducts(String keyword, Pageable pageable){
        Page<Product> productPage = productRepository.searchProducts(keyword, pageable);

        return mapperUtil.toPageResponse(productPage, productMapper::toSummaryResponse);
    }

    public PageResponse<ProductSummaryResponse> getProductsByPriceRange(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ){
        Page<Product> productPage = productRepository.findByPriceRange(minPrice, maxPrice, pageable);

        return mapperUtil.toPageResponse(productPage, productMapper::toSummaryResponse);
    }

    public ProductResponse getProductById(Long id){
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() ->new ResourceNotFoundException("Product", "id", id));

        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request){
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        Product product = productMapper.toEntity(request, category);
        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request){
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        productMapper.updateEntityFromRequest(product, request, category);
        Product updatedProduct = productRepository.save(product);

        return productMapper.toResponse(updatedProduct);
    }

    @Transactional
    public ProductResponse updateProductFiles(Long id, String imageUrl, String modelUrl) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        if (imageUrl != null) {
            product.setImageUrl(imageUrl);
        }
        if (modelUrl != null) {
            product.setModelUrl(modelUrl);
        }

        Product updatedProduct = productRepository.save(product);
        return productMapper.toResponse(updatedProduct);
    }

    @Transactional
    public void deactivateProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        product.setActive(false);
        productRepository.save(product);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        var closed = List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED);
        boolean hasOpenRefs = orderItemRepository
                .existsReferencingProductWithOrderStatusNotIn(id, closed);
        if (hasOpenRefs) {
            throw new BusinessRuleException("Product referenced by active orders (cannot delete). Deactivate instead.");
        }

        var items = orderItemRepository.findAllByProductId(id);
        for (var it : items) {
            it.setProduct(null);
        }
        orderItemRepository.saveAll(items);

        productRepository.delete(p);
    }

    @Transactional
    public void updateStock(Long productId, Integer quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() ->  new ResourceNotFoundException("Product", "id", productId));

        int newStock = product.getStock() + quantity;
        if (newStock < 0) {
            throw new InsufficientStockException(
                    product.getName(),
                    Math.abs(quantity),
                    product.getStock()
            );

        }

        product.setStock(newStock);
        productRepository.save(product);
    }

}
