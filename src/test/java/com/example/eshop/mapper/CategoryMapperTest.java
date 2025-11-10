package com.example.eshop.mapper;

import com.example.eshop.dto.category.CategoryRequest;
import com.example.eshop.dto.category.CategoryResponse;
import com.example.eshop.entity.Category;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Category Mapper Unit Tests")
class CategoryMapperTest {

    private final CategoryMapper mapper = new CategoryMapper();

    @Test
    void toEntityAndToResponseRoundtrip() {
        CategoryRequest req = new CategoryRequest();
        req.setName("Resistor");
        req.setDescription("Electronic Components");

        Category entity = mapper.toEntity(req);
        assertNotNull(entity);
        assertEquals("Resistor", entity.getName());
        assertEquals("Electronic Components", entity.getDescription());

        entity.setId(5L);

        entity.setProducts(null);

        CategoryResponse resp = mapper.toResponse(entity);
        assertNotNull(resp);
        assertEquals(5L, resp.getId());
        assertEquals("Resistor", resp.getName());
        assertEquals("Electronic Components", resp.getDescription());
        assertEquals(0, resp.getProductCount());
    }

    @Test
    void updateEntityFromRequestUpdatesFieldsButKeepsId() {
        Category existing = new Category();
        existing.setId(10L);
        existing.setName("Old");
        existing.setDescription("old-desc");

        CategoryRequest req = new CategoryRequest();
        req.setName("New");
        req.setDescription("new-desc");

        mapper.updateEntityFromRequest(existing, req);

        assertEquals(10L, existing.getId());
        assertEquals("New", existing.getName());
        assertEquals("new-desc", existing.getDescription());
    }

    @Test
    void toResponse_withNull_returnsNull() {
        CategoryResponse resp = mapper.toResponse(null);
        assertNull(resp);
    }
}