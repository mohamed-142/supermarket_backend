package com.supermarket.category.service.impl;

import com.supermarket.category.dto.request.CreateCategoryRequest;
import com.supermarket.category.dto.request.UpdateCategoryRequest;
import com.supermarket.category.dto.response.CategoryResponse;
import com.supermarket.category.entity.Category;
import com.supermarket.category.mapper.CategoryMapper;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.category.service.CategoryService;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        if (categoryRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException(ErrorMessage.CATEGORY_NAME_TAKEN, request.getName());
        }
        Category saved = categoryRepository.save(categoryMapper.toEntity(request));
        log.info("Category created with id={}", saved.getId());
        return categoryMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return categoryRepository.findById(id)
                .map(categoryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CategoryResponse> findAll(Pageable pageable) {
        return PagedResponse.of(categoryRepository.findAll(pageable).map(categoryMapper::toResponse));
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, UpdateCategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, id));

        if (categoryRepository.existsByNameAndIdNot(request.getName(), id)) {
            throw new DuplicateResourceException(ErrorMessage.CATEGORY_NAME_TAKEN, request.getName());
        }

        categoryMapper.updateEntity(request, category);
        log.info("Category updated with id={}", id);
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, id);
        }
        if (!productRepository.findByCategoryId(id).isEmpty()) {
            throw new BusinessValidationException(ErrorMessage.CATEGORY_IN_USE);
        }
        categoryRepository.deleteById(id);
        log.info("Category deleted with id={}", id);
    }
}
