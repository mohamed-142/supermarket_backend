package com.supermarket.category.service;

import com.supermarket.category.dto.request.CreateCategoryRequest;
import com.supermarket.category.dto.request.UpdateCategoryRequest;
import com.supermarket.category.dto.response.CategoryResponse;
import com.supermarket.common.response.PagedResponse;
import org.springframework.data.domain.Pageable;

public interface CategoryService {

    CategoryResponse create(CreateCategoryRequest request);

    CategoryResponse findById(Long id);

    PagedResponse<CategoryResponse> findAll(Pageable pageable);

    CategoryResponse update(Long id, UpdateCategoryRequest request);

    void delete(Long id);
}
