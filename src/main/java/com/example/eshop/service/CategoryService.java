package com.example.eshop.service;

import com.example.eshop.dto.category.CategoryRequest;
import com.example.eshop.dto.category.CategoryResponse;
import com.example.eshop.entity.Category;
import com.example.eshop.exception.BusinessRuleException;
import com.example.eshop.exception.DuplicateResourceException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.CategoryMapper;
import com.example.eshop.repository.CategoryRepository;
import com.example.eshop.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ProductRepository productRepository;

    public List<CategoryResponse> getAllCategories(){
        return categoryRepository.findAll().stream()
                .map(categoryMapper::toResponse)
                .collect(Collectors.toList());
    }

    public CategoryResponse getCategoryById(Long id){

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id)
                );

        return categoryMapper.toResponse(category);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request){
        if(categoryRepository.existsByName(request.getName())){
            throw new DuplicateResourceException("Category", "name", request.getName());
        }

        Category category = categoryMapper.toEntity(request);
        Category savedCategory = categoryRepository.save(category);

        return categoryMapper.toResponse(savedCategory);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request){
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

        if(!category.getName().equals(request.getName()) &&
                categoryRepository.existsByName(request.getName())){
            throw new DuplicateResourceException("Category", "name", request.getName());
        }

        categoryMapper.updateEntityFromRequest(category, request);
        Category updatedCategory = categoryRepository.save(category);

        return categoryMapper.toResponse(updatedCategory);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

        if (productRepository.existsByCategoryIdAndActiveTrue(id)) {
            throw new BusinessRuleException("Category has active products. Deactivate or reassign them first.");
        }

        var inactive = productRepository.findAllByCategoryIdAndActiveFalse(id);
        if (!inactive.isEmpty()) {
            for (var p : inactive) {
                p.setCategory(null);
            }
            productRepository.saveAll(inactive);
        }

        categoryRepository.delete(c);
    }

}
