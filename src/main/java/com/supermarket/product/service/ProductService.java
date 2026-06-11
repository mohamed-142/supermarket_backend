package com.supermarket.product.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {

    ProductResponse create(CreateProductRequest request);

    ProductResponse findById(Long id);

    ProductResponse findByBarcode(String barcode);

    PagedResponse<ProductResponse> findAll(String search, Long categoryId, Boolean activeOnly, Pageable pageable);

    List<ProductResponse> findLowStock();

    ProductResponse update(Long id, UpdateProductRequest request);

    void delete(Long id);
}
