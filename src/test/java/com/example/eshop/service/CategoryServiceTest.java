package com.example.eshop.service;

import com.example.eshop.dto.category.CategoryRequest;
import com.example.eshop.dto.category.CategoryResponse;
import com.example.eshop.entity.Category;
import com.example.eshop.exception.DuplicateResourceException;
import com.example.eshop.exception.ResourceNotFoundException;
import com.example.eshop.mapper.CategoryMapper;
import com.example.eshop.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static java.util.Collections.singletonList;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Category Service Unit Tests")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryService categoryService;

    private Category category;
    private CategoryRequest request;
    private CategoryResponse response;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1L);
        category.setName("Electronic");

        request = new CategoryRequest();
        request.setName("Electronic");

        response = new CategoryResponse();
        response.setId(1L);
        response.setName("Electronic");
    }

    @Test
    void getAllCategoriesReturnsMappedList() {
        when(categoryRepository.findAll()).thenReturn(singletonList(category));
        when(categoryMapper.toResponse(category)).thenReturn(response);

        List<CategoryResponse> result = categoryService.getAllCategories();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Electronic", result.get(0).getName());
        verify(categoryRepository).findAll();
    }

    @Test
    void getCategoryByIdNotFoundThrows() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> categoryService.getCategoryById(99L));

        assertTrue(ex.getMessage().contains("Category"));
    }

    @Test
    void createCategoryDuplicateNameThrows() {
        when(categoryRepository.existsByName("Electronic")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> categoryService.createCategory(request));

        assertTrue(ex.getMessage().contains("Category"));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createCategorySuccessReturnsResponse() {
        when(categoryRepository.existsByName("Electronic")).thenReturn(false);
        when(categoryMapper.toEntity(request)).thenReturn(category);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        CategoryResponse result = categoryService.createCategory(request);

        assertNotNull(result);
        assertEquals("Electronic", result.getName());
        verify(categoryRepository).save(category);
    }

    @Test
    void updateCategoryDuplicateNameThrows() {
        Category existing = new Category();
        existing.setId(2L);
        existing.setName("Others");

        CategoryRequest updateReq = new CategoryRequest();
        updateReq.setName("Electronic");

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByName("Electronic")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> categoryService.updateCategory(2L, updateReq));

        assertTrue(ex.getMessage().contains("Category"));
    }

    @Test
    void updateCategorySuccessReturnsUpdated() {
        Category existing = new Category();
        existing.setId(1L);
        existing.setName("OldName");

        CategoryRequest updateReq = new CategoryRequest();
        updateReq.setName("NewName");

        Category updated = new Category();
        updated.setId(1L);
        updated.setName("NewName");

        CategoryResponse updatedResp = new CategoryResponse();
        updatedResp.setId(1L);
        updatedResp.setName("NewName");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByName("NewName")).thenReturn(false);
        doAnswer(invocation -> {
            existing.setName(updateReq.getName());
            return null;
        }).when(categoryMapper).updateEntityFromRequest(existing, updateReq);

        when(categoryRepository.save(existing)).thenReturn(updated);
        when(categoryMapper.toResponse(updated)).thenReturn(updatedResp);

        CategoryResponse result = categoryService.updateCategory(1L, updateReq);

        assertEquals("NewName", result.getName());
        verify(categoryRepository).save(existing);
    }

    @Test
    void deleteCategoryNotFoundThrows() {
        when(categoryRepository.existsById(5L)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> categoryService.deleteCategory(5L));

        assertTrue(ex.getMessage().contains("Category"));
    }

    @Test
    void deleteCategoryExistsDeletes() {
        when(categoryRepository.existsById(1L)).thenReturn(true);

        categoryService.deleteCategory(1L);

        verify(categoryRepository).deleteById(1L);
    }
}