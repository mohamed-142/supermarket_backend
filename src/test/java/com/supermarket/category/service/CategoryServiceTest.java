package com.supermarket.category.service;

import com.supermarket.category.dto.request.CreateCategoryRequest;
import com.supermarket.category.dto.request.UpdateCategoryRequest;
import com.supermarket.category.dto.response.CategoryResponse;
import com.supermarket.category.entity.Category;
import com.supermarket.category.mapper.CategoryMapper;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.category.service.impl.CategoryServiceImpl;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private CategoryMapper categoryMapper;
    @Mock private ProductRepository productRepository;
    @InjectMocks private CategoryServiceImpl categoryService;

    private Category category;
    private CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {
        category = new Category();
        ReflectionTestUtils.setField(category, "id", 1L);
        category.setNameAr("Electronics");
        category.setDescription("Electronic products");

        categoryResponse = CategoryResponse.builder()
                .id(1L)
                .nameAr("Electronics")
                .description("Electronic products")
                .build();
    }

    @Test
    void create_success() {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("Electronics");
        request.setDescription("Electronic products");

        when(categoryRepository.existsByNameAr("Electronics")).thenReturn(false);
        when(categoryMapper.toEntity(request)).thenReturn(category);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toResponse(category)).thenReturn(categoryResponse);

        CategoryResponse result = categoryService.create(request);

        assertThat(result.getNameAr()).isEqualTo("Electronics");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void create_duplicateName_throwsDuplicateResourceException() {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("Electronics");

        when(categoryRepository.existsByNameAr("Electronics")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Electronics");

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void findById_success() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryMapper.toResponse(category)).thenReturn(categoryResponse);

        CategoryResponse result = categoryService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getNameAr()).isEqualTo("Electronics");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void findAll_success() {
        Pageable pageable = PageRequest.of(0, 25);
        Page<Category> page = new PageImpl<>(List.of(category));

        when(categoryRepository.findAll(pageable)).thenReturn(page);
        when(categoryMapper.toResponse(category)).thenReturn(categoryResponse);

        PagedResponse<CategoryResponse> result = categoryService.findAll(pageable);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getNameAr()).isEqualTo("Electronics");
    }

    @Test
    void update_success() {
        UpdateCategoryRequest request = new UpdateCategoryRequest();
        request.setNameAr("Updated Electronics");
        request.setDescription("Updated description");

        CategoryResponse updatedResponse = CategoryResponse.builder()
                .id(1L)
                .nameAr("Updated Electronics")
                .description("Updated description")
                .build();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameArAndIdNot("Updated Electronics", 1L)).thenReturn(false);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toResponse(category)).thenReturn(updatedResponse);

        CategoryResponse result = categoryService.update(1L, request);

        assertThat(result.getNameAr()).isEqualTo("Updated Electronics");
        verify(categoryMapper).updateEntity(request, category);
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        UpdateCategoryRequest request = new UpdateCategoryRequest();
        request.setNameAr("Updated");

        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_duplicateName_throwsDuplicateResourceException() {
        UpdateCategoryRequest request = new UpdateCategoryRequest();
        request.setNameAr("Existing Name");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameArAndIdNot("Existing Name", 1L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.update(1L, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Existing Name");

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void delete_success() {
        when(categoryRepository.existsById(1L)).thenReturn(true);

        categoryService.delete(1L);

        verify(categoryRepository).deleteById(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(categoryRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(categoryRepository, never()).deleteById(anyLong());
    }
}
